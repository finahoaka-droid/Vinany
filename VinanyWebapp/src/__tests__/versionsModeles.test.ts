// @vitest-environment jsdom
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { library } from '@fortawesome/fontawesome-svg-core'
import { fas } from '@fortawesome/free-solid-svg-icons'
import { FontAwesomeIcon } from '@fortawesome/vue-fontawesome'
import { AxiosError, type AxiosResponse } from 'axios'
import i18n from '@/config/i18n'
import type { EntrainementProgression } from '@/models/EntrainementModel'
import type { VersionModele } from '@/models/VersionModele'
import { EntrainementService } from '@/services/EntrainementService'
import { RecommandationService } from '@/services/RecommandationService'
import { SimulationService } from '@/services/SimulationService'
import { VersionModeleService } from '@/services/VersionModeleService'
import EntrainementView from '@/views/entrainement/EntrainementView.vue'
import RecommandationView from '@/views/recommandation/RecommandationView.vue'
import SimulationView from '@/views/simulation/SimulationView.vue'

library.add(fas)

function version(id: number, cible: string, valeurs: Partial<VersionModele> = {}): VersionModele {
  return {
    id,
    entrainementId: 'e1',
    cible,
    nom: null,
    date: '2026-12-28T08:00:00',
    algorithme: 'Random Forest',
    algorithmeCode: 'RANDOM_FOREST',
    verdict: 'FIABLE',
    nbPublications: 120,
    versionEncodeur: '1',
    compatibilite: 'COMPATIBLE',
    utilisable: true,
    ...valeurs,
  }
}

const VERSIONS = [
  version(42, 'reactions_classe'),
  version(41, 'commentaires_classe'),
  version(39, 'reactions_classe'),
  version(38, 'commentaires_classe'),
  version(12, 'reactions_classe', { utilisable: false, compatibilite: 'INCOMPATIBLE' }),
]

function prediction(id: number, valeurs = {}) {
  return {
    cible: '',
    applicable: true,
    classePredite: 'eleve',
    probabilite: 96,
    fiabilite: 'FIABLE',
    avertissement: '',
    probabilitesParClasse: { eleve: 96 },
    modele: version(id, ''),
    ...valeurs,
  }
}

function refus(code: string) {
  const reponse = { status: 404, data: { message: code, errors: { code } } } as AxiosResponse
  return new AxiosError(code, undefined, undefined, undefined, reponse)
}

function monter(vue: object) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:p(.*)*', component: { template: '<div/>' } }],
  })
  return mount(vue, {
    global: {
      plugins: [createPinia(), router, i18n],
      components: { 'font-awesome-icon': FontAwesomeIcon },
    },
  })
}

beforeEach(() => {
  vi.restoreAllMocks()
})

describe('versions des modèles', () => {
  it('choisit une version par cible et revient au dernier sans toucher aux autres', async () => {
    vi.spyOn(VersionModeleService, 'lister').mockResolvedValue(VERSIONS)
    const predire = vi.spyOn(SimulationService, 'predire').mockResolvedValue({
      message: '',
      erreur: null,
      reactions: prediction(39, {
        fiabilite: 'NON_FIABLE',
        avertissement: "[!] Modèle pas meilleur que le hasard : ne pas s'y fier.",
      }),
      commentaires: prediction(38),
      vues: prediction(0, {
        classePredite: 'inconnue',
        probabilite: 0,
        fiabilite: null,
        avertissement: 'Modèle des vues non encore entraîné.',
        modele: null,
      }),
    })
    const vue = monter(SimulationView)
    await flushPromises()
    expect(vue.get('#version-vues_classe').attributes('disabled')).toBeDefined()
    expect(
      vue.get('#version-reactions_classe option[value="12"]').attributes('disabled'),
    ).toBeDefined()

    const envoye = async () => {
      await vue.get('form').trigger('submit')
      await flushPromises()
      return predire.mock.lastCall![0].modelesParCible
    }
    expect(await envoye()).toEqual({})
    await vue.get('#version-reactions_classe').setValue('39')
    await vue.get('#version-commentaires_classe').setValue('38')
    expect(await envoye()).toEqual({ reactions_classe: 39, commentaires_classe: 38 })
    const texte = vue.text()
    expect(texte).toContain('Modèle n° 39')
    expect(texte).toContain('Modèle n° 38')
    // Une probabilité de 96 % ne masque pas l'avertissement.
    expect(texte).toContain("Modèle pas meilleur que le hasard : ne pas s'y fier.")
    expect(texte).toContain('Modèle des vues non encore entraîné.')
    expect(texte).toContain('Indisponible')

    await vue.get('#version-reactions_classe').setValue('')
    expect(await envoye()).toEqual({ commentaires_classe: 38 })
  })

  it('recharge la liste quand une version choisie a disparu', async () => {
    const lister = vi.spyOn(VersionModeleService, 'lister').mockResolvedValue(VERSIONS)
    vi.spyOn(SimulationService, 'predire').mockRejectedValue(refus('MODELE_INTROUVABLE'))
    const vue = monter(SimulationView)
    await flushPromises()
    await vue.get('#version-reactions_classe').setValue('39')
    lister.mockResolvedValue(VERSIONS.filter((v) => v.id !== 39))
    await vue.get('form').trigger('submit')
    await flushPromises()
    expect(vue.text()).toContain('Un modèle choisi a été supprimé.')
    expect(vue.get<HTMLSelectElement>('#version-reactions_classe').element.value).toBe('')
  })

  it('calcule les conseils avec les modèles affichés', async () => {
    const objectif = (id: number) => ({
      modele: version(id, 'reactions_classe'),
      classes: ['faible', 'eleve'],
      descriptions: { eleve: '167 réactions ou plus' },
    })
    const lire = vi.spyOn(RecommandationService, 'getObjectifs').mockResolvedValue({
      reactions_classe: objectif(39),
      vues_classe: { modele: null, classes: [], descriptions: {} },
    })
    const calculer = vi
      .spyOn(RecommandationService, 'recommander')
      .mockRejectedValue(refus('MODELE_INTROUVABLE'))
    const vue = monter(RecommandationView)
    await flushPromises()
    expect(vue.get('#objectif-vues_classe').attributes('disabled')).toBeDefined()
    expect(vue.text()).toContain('167 réactions ou plus')
    await vue.get('#objectif-reactions_classe').setValue('eleve')
    lire.mockResolvedValue({ reactions_classe: objectif(42) })
    const lancer = vue.findAll('button').find((b) => b.text().includes('Calculer'))!
    await lancer.trigger('click')
    await flushPromises()
    expect(calculer.mock.lastCall![0].modelesParCible).toEqual({ reactions_classe: 39 })
    expect(vue.text()).toContain('Un modèle affiché a été supprimé.')
    expect(vue.get<HTMLSelectElement>('#objectif-reactions_classe').element.value).toBe('eleve')
    await lancer.trigger('click')
    await flushPromises()
    expect(calculer.mock.lastCall![0].modelesParCible).toEqual({ reactions_classe: 42 })
  })
})

describe('entraînement en tâche de fond', () => {
  const etat = (valeurs: Partial<EntrainementProgression>): EntrainementProgression => ({
    executionId: 'e2',
    etat: 'EN_COURS',
    enCours: true,
    actuel: 1,
    total: 3,
    message: 'Évaluation des commentaires.',
    dateCreation: '2026-12-28T08:00:00Z',
    dateFin: null,
    resultat: null,
    erreur: null,
    ...valeurs,
  })
  const fini = etat({
    etat: 'TERMINE',
    enCours: false,
    actuel: 3,
    resultat: { message: '3 modèle(s)', erreur: null, cibles: [], nbPublications: 1545 },
  })

  beforeEach(() => {
    vi.useFakeTimers()
  })
  afterEach(() => {
    vi.useRealTimers()
  })

  it('reprend le suivi au retour sur la page, malgré une lecture ratée', async () => {
    const historique = vi.spyOn(EntrainementService, 'getHistorique').mockResolvedValue([])
    const lire = vi
      .spyOn(EntrainementService, 'getProgression')
      .mockResolvedValueOnce(etat({}))
      .mockRejectedValueOnce(new Error('réseau'))
      .mockResolvedValue(fini)
    const vue = monter(EntrainementView)
    await flushPromises()
    expect(vue.text()).toContain('Évaluation des commentaires.')
    expect(vue.text()).toContain('1/3')
    historique.mockResolvedValue([fini])
    await vi.advanceTimersByTimeAsync(1000)
    expect(vue.text()).toContain('1/3')
    await vi.advanceTimersByTimeAsync(1000)
    expect(vue.text()).toContain('publications')
    expect(vue.text()).toContain('Rapport affiché')
    await vi.advanceTimersByTimeAsync(5000)
    expect(lire).toHaveBeenCalledTimes(3)
  })

  it('arrête le suivi en quittant la page', async () => {
    vi.spyOn(EntrainementService, 'getHistorique').mockResolvedValue([])
    const lire = vi.spyOn(EntrainementService, 'getProgression').mockResolvedValue(etat({}))
    const vue = monter(EntrainementView)
    await flushPromises()
    vue.unmount()
    await vi.advanceTimersByTimeAsync(5000)
    expect(lire).toHaveBeenCalledOnce()
  })

  it("affiche l'échec et garde le dernier rapport valable", async () => {
    vi.spyOn(EntrainementService, 'getProgression').mockResolvedValue(
      etat({ etat: 'ERREUR', enCours: false, erreur: "L'entraînement a été interrompu." }),
    )
    vi.spyOn(EntrainementService, 'getHistorique').mockResolvedValue([
      etat({ executionId: 'e3', etat: 'ERREUR', enCours: false, erreur: 'x' }),
      fini,
    ])
    const vue = monter(EntrainementView)
    await flushPromises()
    expect(vue.text()).toContain("L'entraînement a été interrompu.")
    expect(vue.text()).toContain('3 modèle(s)')
  })
})
