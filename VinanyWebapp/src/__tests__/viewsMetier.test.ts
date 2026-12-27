// @vitest-environment jsdom
import { describe, it, expect, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import { library } from '@fortawesome/fontawesome-svg-core'
import { fas } from '@fortawesome/free-solid-svg-icons'
import { FontAwesomeIcon } from '@fortawesome/vue-fontawesome'
import i18n from '@/config/i18n'
import CollecteConfigForm from '@/components/collecte/CollecteConfigForm.vue'
import type { ConfigurationFacebookInfo } from '@/models/CollecteModel'
import { CollecteService } from '@/services/CollecteService'
import CollecteView from '@/views/collecte/CollecteView.vue'

vi.mock('@/services/CollecteService', () => ({
  CollecteService: {
    getConfiguration: vi.fn(),
    enregistrerConfiguration: vi.fn(),
    testConnexion: vi.fn(),
    getProgression: async () => ({
      enCours: false,
      total: 100,
      actuel: 40,
      pourcentage: 40,
      etape: 'ENCODAGE',
      message: 'x',
      since: null,
      until: null,
      resultat: {
        nbPublicationsCollectees: 10,
        nbLignesBrutes: 10,
        nbLignesEncoded: 10,
        cheminCsvTrace: '/a.csv',
        since: '',
        until: '',
        message: '',
        erreurApi: null,
      },
      erreur: null,
    }),
    reinitialiser: async () => ({}),
  },
}))
vi.mock('@/services/EntrainementService', () => ({
  EntrainementService: {
    getDernierResultat: async () => ({
      message: 'ok',
      erreur: null,
      cibles: [
        {
          cible: 'reactions_classe',
          verdict: 'FIABLE',
          modele: 'J48',
          accuracy: 70,
          baseline: 50,
          nbInstances: 120,
          resume: 'rapport',
          stocke: true,
          nomModeleDb: 'm1',
        },
        {
          cible: 'vues_classe',
          verdict: 'INSUFFISANT',
          modele: 'aucun',
          accuracy: null,
          baseline: null,
          nbInstances: null,
          resume: '',
          stocke: false,
          nomModeleDb: null,
        },
      ],
    }),
  },
}))
vi.mock('@/services/SimulationService', () => ({
  SimulationService: {
    predire: async () => ({
      message: '',
      erreur: null,
      reactions: {
        cible: 'r',
        applicable: true,
        classePredite: 'moyen',
        probabilite: 61.2,
        fiabilite: 'FIABLE',
        avertissement: '',
        probabilitesParClasse: { faible: 20, moyen: 61.2 },
        reperes: {
          faible: '0 à 16 réactions',
          moyen: '17 à 120 réactions',
          eleve: '121 réactions ou plus',
        },
      },
      commentaires: {
        cible: 'c',
        applicable: true,
        classePredite: 'eleve',
        probabilite: 55,
        fiabilite: 'NON_FIABLE',
        avertissement: '',
        probabilitesParClasse: { faible: 45, eleve: 55 },
        reperes: { faible: 'aucun commentaire', eleve: '1 commentaire ou plus' },
      },
      vues: {
        cible: 'v',
        applicable: false,
        classePredite: 'non_applicable',
        probabilite: 0,
        fiabilite: 'NON_APPLICABLE',
        avertissement: '',
        probabilitesParClasse: {},
      },
    }),
  },
}))

library.add(fas)
const router = createRouter({
  history: createMemoryHistory(),
  routes: [{ path: '/:p(.*)*', component: { template: '<div/>' } }],
})
const opts = () => ({
  global: {
    plugins: [createPinia(), router, i18n],
    components: { 'font-awesome-icon': FontAwesomeIcon },
  },
})

const sansPage: ConfigurationFacebookInfo = {
  configuree: false,
  source: 'AUCUNE',
  pageId: null,
  nomPage: null,
  tokenApercu: null,
  dateModification: null,
}

const pageConfiguree: ConfigurationFacebookInfo = {
  configuree: true,
  source: 'INTERFACE',
  pageId: '123456',
  nomPage: 'Ma Page',
  tokenApercu: '••••',
  dateModification: '2026-12-27T12:00:00',
}

async function monterCollecte(configuration: ConfigurationFacebookInfo) {
  vi.mocked(CollecteService.getConfiguration).mockResolvedValueOnce(configuration)
  vi.mocked(CollecteService.testConnexion).mockResolvedValue(
    configuration.configuree
      ? { id: '123456' }
      : { error: { message: 'Aucune page Facebook configurée' } },
  )
  const vue = mount(CollecteView, opts())
  await flushPromises()
  return vue
}

describe('views métier', () => {
  it('CollecteView affiche un formulaire vide sans page configurée', async () => {
    const vue = await monterCollecte(sansPage)
    const config = vue.getComponent(CollecteConfigForm)
    expect(config.text()).toContain("Aucune page configurée pour l'instant.")
    expect(config.get<HTMLInputElement>('input[type="text"]').element.value).toBe('')
    expect(config.get<HTMLInputElement>('input[type="password"]').element.value).toBe('')
  })

  it('CollecteView affiche la page configurée et la progression de la collecte', async () => {
    const w = await monterCollecte(pageConfiguree)
    const config = w.getComponent(CollecteConfigForm)
    expect(config.get<HTMLInputElement>('input[type="text"]').element.value).toBe('123456')
    expect(config.get<HTMLInputElement>('input[type="password"]').element.value).toBe('')
    expect(config.text()).toContain('Mis à jour le')
    const t = w.text()
    expect(t).toContain('Collecte de Données Facebook')
    expect(config.text()).toContain('Ma Page')
    expect(t).toContain('40/100 publications')
    expect(t).toContain('Collecte terminée avec succès')
    expect(w.findAll('svg').length).toBeGreaterThan(5)
    const inputs = w.findAll('input[type="date"]')
    expect(inputs.length).toBe(2)
    await inputs[0].setValue('2025-01-01')
    await inputs[0].trigger('input')
    expect((inputs[0].element as HTMLInputElement).value).toBe('2025-01-01')
  })
  it('CollecteView affiche le refus du jeton et conserve la page existante', async () => {
    const message = 'Ce jeton ne correspond pas à la page indiquée.'
    vi.mocked(CollecteService.enregistrerConfiguration).mockRejectedValueOnce({
      isAxiosError: true,
      response: { status: 400, data: { message } },
    })
    const vue = await monterCollecte(pageConfiguree)
    const config = vue.getComponent(CollecteConfigForm)
    await config.get('input[type="text"]').setValue('987654')
    await config.get('input[type="password"]').setValue('jeton-fictif')
    await config.get('form').trigger('submit')
    await flushPromises()

    expect(CollecteService.enregistrerConfiguration).toHaveBeenCalledWith({
      pageId: '987654',
      accessToken: 'jeton-fictif',
    })
    expect(config.text()).toContain(message)
    expect(config.text()).toContain('Ma Page')
    expect(config.emitted('saved')).toBeUndefined()
  })

  it('EntrainementView', async () => {
    const { default: V } = await import('@/views/entrainement/EntrainementView.vue')
    const w = mount(V, opts())
    await flushPromises()
    const t = w.text()
    expect(t).toContain('Entraînement des Modèles Weka')
    expect(t).toContain('FIABLE')
    expect(t).toContain('+20.0%')
    expect(t).toContain('120 publications')
    await w
      .findAll('button')
      .find((b) => b.text().includes('rapport Weka'))!
      .trigger('click')
    expect(w.text()).toContain('rapport')
  })
  it('SimulationView', async () => {
    const { default: V } = await import('@/views/simulation/SimulationView.vue')
    const w = mount(V, opts())
    await flushPromises()
    expect(w.text()).toContain("Prêt à simuler l'impact de votre post")
    // select -> type vidéo => champs vidéo
    const sel = w.findAll('select')[0]
    await sel.setValue('video')
    expect(w.text()).toContain('Durée vidéo')
    // preset
    await w
      .findAll('button')
      .find((b) => b.text() === 'Album')!
      .trigger('click')
    await flushPromises()
    await w.find('form').trigger('submit')
    await flushPromises()
    const t = w.text()
    expect(t).toContain('Réactions attendues')
    expect(t).toContain('61.2%')
    expect(t).toContain('Moyen')
    expect(t).toContain('17 à 120 réactions')
    expect(t).toContain('Non applicable')
    expect(t).toContain('1 commentaire ou plus')
  })
})
