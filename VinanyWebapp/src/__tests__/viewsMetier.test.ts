// @vitest-environment jsdom
import { describe, it, expect, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, type Pinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import { library } from '@fortawesome/fontawesome-svg-core'
import { fas } from '@fortawesome/free-solid-svg-icons'
import { FontAwesomeIcon } from '@fortawesome/vue-fontawesome'
import i18n from '@/config/i18n'
import type { PageFacebook } from '@/models/PageModel'
import { usePagesStore } from '@/stores/usePagesStore'
import { pageFictive } from './pageFictive'
import { CollecteService } from '@/services/CollecteService'
import CollecteView from '@/views/collecte/CollecteView.vue'

vi.mock('@/services/CollecteService', () => ({
  CollecteService: {
    lancerCollecteAsync: vi.fn(),
    lancerCollecteRapide: vi.fn(),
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
vi.mock('@/services/EntrainementService', () => {
  const resultat = {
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
  }
  const termine = {
    executionId: 'e1',
    etat: 'PARTIEL',
    enCours: false,
    actuel: 3,
    total: 3,
    message: 'ok',
    dateCreation: '2026-12-28T08:00:00Z',
    dateFin: '2026-12-28T08:01:00Z',
    resultat,
    erreur: null,
  }
  return {
    EntrainementService: {
      getProgression: async () => termine,
      getHistorique: async () => [termine],
    },
  }
})
vi.mock('@/services/VersionModeleService', () => ({
  VersionModeleService: { lister: async () => [] },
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
  routes: [
    { path: '/pages/:id', name: 'page', component: { template: '<div/>' } },
    { path: '/:p(.*)*', component: { template: '<div/>' } },
  ],
})
const opts = () => ({
  global: {
    plugins: [createPinia(), router, i18n],
    components: { 'font-awesome-icon': FontAwesomeIcon },
  },
})

async function monterCollecte(page?: PageFacebook) {
  vi.mocked(CollecteService.testConnexion).mockReset().mockResolvedValue({ id: 'page' })
  const options = opts()
  usePagesStore(options.global.plugins[0] as Pinia).definir('compte', page ? [page] : [])
  const vue = mount(CollecteView, options)
  await flushPromises()
  return vue
}

describe('views métier', () => {
  it('CollecteView propose la collecte immédiate pour une page non enregistrée', async () => {
    const vue = await monterCollecte(pageFictive({ typeCode: 'NON_ENREGISTREE', acces: null }))
    expect(vue.text()).toContain('Aucun jeton n’est enregistré.')
    expect(vue.get<HTMLInputElement>('#rapide-page').element.value).toBe('123456')
    expect(vue.findAll('form')).toHaveLength(1)
    expect(CollecteService.testConnexion).not.toHaveBeenCalled()
  })

  it('CollecteView lance une première collecte sans page', async () => {
    const progression = vi.spyOn(CollecteService, 'getProgression')
    const lancer = vi
      .mocked(CollecteService.lancerCollecteRapide)
      .mockRejectedValueOnce(new Error('réseau'))
      .mockResolvedValueOnce({ rattachementId: 'page-9', executionId: 'tache' })
    const vue = await monterCollecte()
    const choisir = vi.spyOn(usePagesStore(), 'choisir').mockResolvedValue()
    expect(progression).not.toHaveBeenCalled()
    expect(vue.text()).toContain('Le jeton sera oublié à la fin de la collecte.')

    await vue.get('#rapide-debut').setValue('2026-02-01')
    await vue.get('#rapide-fin').setValue('2026-01-01')
    await vue.get('form').trigger('submit')
    expect(vue.text()).toContain('La date de fin doit suivre la date de début.')
    expect(lancer).not.toHaveBeenCalled()

    await vue.get('#rapide-fin').setValue('2026-03-01')
    await vue.get('#rapide-page').setValue(' 654321 ')
    await vue.get('#rapide-jeton').setValue(' jeton ')
    await vue.get('form').trigger('submit')
    await flushPromises()
    expect(choisir).not.toHaveBeenCalled()
    await vue.get('form').trigger('submit')
    await flushPromises()
    expect(lancer).toHaveBeenLastCalledWith({
      pageId: '654321',
      accessToken: 'jeton',
      since: '2026-02-01',
      until: '2026-03-01',
      enregistrer: false,
    })
    expect(vue.get<HTMLInputElement>('#rapide-jeton').element.value).toBe('')
    expect(choisir).toHaveBeenCalledWith('page-9', '/collecte')
  })

  it('CollecteView affiche la page active et la progression de la collecte', async () => {
    const w = await monterCollecte(pageFictive())
    const t = w.text()
    expect(t).toContain('Collecte de Données Facebook')
    expect(t).toContain('Ma Page')
    expect(t).toContain('40/100 publications')
    expect(t).toContain('Collecte terminée avec succès')
    expect(w.findAll('svg').length).toBeGreaterThan(5)
    const inputs = w.findAll('input[type="date"]')
    expect(inputs.length).toBe(2)
    await inputs[0].setValue('2025-01-01')
    await inputs[0].trigger('input')
    expect((inputs[0].element as HTMLInputElement).value).toBe('2025-01-01')
  })

  it('CollecteView affiche un lancement refusé', async () => {
    vi.mocked(CollecteService.lancerCollecteAsync).mockRejectedValueOnce({
      response: { data: { message: 'Le jeton enregistré est illisible.' } },
    })
    const vue = await monterCollecte(pageFictive())
    await vue.get('form').trigger('submit')
    await flushPromises()
    expect(vue.text()).toContain('Le jeton enregistré est illisible.')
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
    const sel = w.findAll('select').find((s) => s.find('option[value="video"]').exists())!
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
