import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { createPinia, setActivePinia } from 'pinia'
import axios from 'axios'
import { creerClientHttp, oublierJetonCsrf, surFinDeSession } from '@/services/http'
import { CompteService } from '@/services/CompteService'
import { useSessionStore } from '@/stores/useSessionStore'
import { verifierAcces } from '@/router/gardes'
import { cheminInterne, rechargerVers } from '@/utils/navigation'
import type { Compte } from '@/models/CompteModel'

vi.mock('@/utils/navigation', async (original) => ({
  ...(await original<typeof import('@/utils/navigation')>()),
  rechargerVers: vi.fn(),
}))

const compte: Compte = {
  id: '1',
  identifiant: 'alice',
  motDePasseAChanger: false,
  accesDonnees: true,
}

function erreurApi(status: number, code: string, config?: InternalAxiosRequestConfig) {
  const response = { status, data: { message: 'refus', errors: { code } } } as AxiosResponse
  return new AxiosError('refus', 'ERR', config, null, response)
}

beforeEach(() => {
  vi.restoreAllMocks()
  vi.mocked(rechargerVers).mockReset()
  oublierJetonCsrf()
  setActivePinia(createPinia())
})

describe('client HTTP', () => {
  const simulerJetons = () => {
    let n = 0
    return vi
      .spyOn(axios, 'get')
      .mockImplementation(async () => ({ data: { enTete: 'X-CSRF-TOKEN', jeton: `j${++n}` } }))
  }

  it('ajoute le jeton CSRF aux écritures seulement et le garde en mémoire', async () => {
    const jetons = simulerJetons()
    const recus: unknown[] = []
    const client = creerClientHttp({
      adapter: async (config) => {
        recus.push(config.headers.get('X-CSRF-TOKEN') ?? null)
        return { data: 'ok', status: 200, statusText: '', headers: {}, config }
      },
    })
    await client.get('/a')
    await client.post('/b')
    await client.delete('/c')
    expect(recus).toEqual([null, 'j1', 'j1'])
    expect(jetons).toHaveBeenCalledTimes(1)
  })

  it('rejoue une seule fois une écriture refusée pour un jeton périmé', async () => {
    simulerJetons()
    const recus: unknown[] = []
    let refuserToujours = false
    const client = creerClientHttp({
      adapter: async (config) => {
        const jeton = config.headers.get('X-CSRF-TOKEN')
        recus.push([jeton, config.data])
        if (refuserToujours || jeton === 'j1') throw erreurApi(403, 'CSRF_INVALIDE', config)
        return { data: 'ok', status: 200, statusText: '', headers: {}, config }
      },
    })
    expect((await client.post('/b', { x: 1 })).data).toBe('ok')
    expect(recus).toEqual([
      ['j1', '{"x":1}'],
      ['j2', '{"x":1}'],
    ])

    refuserToujours = true
    recus.length = 0
    await expect(client.post('/b')).rejects.toThrow()
    expect(recus).toHaveLength(2)
  })

  it('signale la fin de session, même quand un fichier était attendu', async () => {
    const fin = vi.fn()
    surFinDeSession(fin)
    const client = creerClientHttp({
      adapter: async (config) => {
        const e = erreurApi(401, 'SESSION_REQUISE', config)
        const texte = JSON.stringify(e.response!.data)
        const blob = new Blob([texte])
        blob.text = async () => texte
        e.response!.data = blob
        throw e
      },
    })
    await expect(client.get('/export')).rejects.toThrow()
    expect(fin).toHaveBeenCalledWith('SESSION_REQUISE')
  })
})

describe('session', () => {
  it('distingue une absence de session d’un serveur arrêté', async () => {
    const session = useSessionStore()
    const moi = vi.spyOn(CompteService, 'moi').mockRejectedValueOnce(new AxiosError('réseau'))
    await session.charger()
    expect(session.serveurInjoignable).toBe(true)
    expect(session.estChargee).toBe(false)

    moi.mockRejectedValueOnce(erreurApi(401, 'SESSION_REQUISE'))
    await session.charger()
    expect(session.serveurInjoignable).toBe(false)
    expect(session.estChargee).toBe(true)
    expect(session.estConnecte).toBe(false)
  })

  it('recharge la page après la déconnexion, sauf si elle a échoué', async () => {
    const session = useSessionStore()
    session.definir(compte)
    const deconnecter = vi
      .spyOn(CompteService, 'deconnecter')
      .mockRejectedValueOnce(new AxiosError('réseau'))
    await expect(session.deconnecter()).rejects.toThrow()
    expect(session.estConnecte).toBe(true)
    expect(rechargerVers).not.toHaveBeenCalled()

    deconnecter.mockResolvedValueOnce()
    await session.deconnecter()
    expect(session.estConnecte).toBe(false)
    expect(rechargerVers).toHaveBeenCalledWith('/')
  })
})

describe('gardes du routeur', () => {
  const route = (name: string, meta = {}) => ({
    name,
    path: `/${name}`,
    fullPath: `/${name}?a=1`,
    meta,
  })
  const visiteur = { publique: true, visiteur: true }

  it('demande une connexion et garde l’écran voulu', () => {
    expect(verifierAcces(route('accueil', visiteur), null)).toBe(true)
    expect(verifierAcces(route('simulation'), null)).toEqual({
      name: 'connexion',
      query: { suite: '/simulation?a=1' },
    })
  })

  it('renvoie un compte connecté vers son espace', () => {
    expect(verifierAcces(route('connexion', visiteur), compte)).toEqual({ name: 'home' })
    expect(verifierAcces(route('donnees-personnelles', { publique: true }), compte)).toBe(true)
  })

  it('ferme les écrans de données à un compte sans page', () => {
    const sansPage = { ...compte, accesDonnees: false }
    expect(verifierAcces(route('collecte', { donnees: true }), sansPage)).toEqual({ name: 'home' })
    expect(verifierAcces(route('collecte', { donnees: true }), compte)).toBe(true)
    expect(verifierAcces(route('compte'), sansPage)).toBe(true)
  })

  it('impose le remplacement du mot de passe provisoire', () => {
    const provisoire = { ...compte, motDePasseAChanger: true }
    expect(verifierAcces(route('home'), provisoire)).toEqual({ name: 'mot-de-passe' })
    expect(verifierAcces(route('mot-de-passe'), provisoire)).toBe(true)
  })

  it('refuse un retour vers un autre site', () => {
    expect(cheminInterne('/simulation?a=1')).toBe('/simulation?a=1')
    for (const v of ['//site.test', '/\\site.test', 'https://site.test', undefined, ['/a']]) {
      expect(cheminInterne(v)).toBe('/home')
    }
  })
})
