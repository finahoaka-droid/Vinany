// @vitest-environment jsdom
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { library } from '@fortawesome/fontawesome-svg-core'
import { fas } from '@fortawesome/free-solid-svg-icons'
import { FontAwesomeIcon } from '@fortawesome/vue-fontawesome'
import i18n from '@/config/i18n'
import { FacebookService } from '@/services/FacebookService'
import { PageService } from '@/services/PageService'
import { usePagesStore } from '@/stores/usePagesStore'
import { rechargerVers } from '@/utils/navigation'
import { echeanceDe, echeanceProche, type AccesPage } from '@/models/PageModel'
import type { ChoixFacebook } from '@/models/FacebookModel'
import PagesView from '@/views/pages/PagesView.vue'
import PageView from '@/views/pages/PageView.vue'
import ChoixFacebookView from '@/views/pages/ChoixFacebookView.vue'
import { pageFictive } from './pageFictive'

vi.mock('@/utils/navigation', () => ({ rechargerVers: vi.fn() }))
library.add(fas)

const dans = (jours: number) => new Date(Date.now() + jours * 86_400_000).toISOString()

const acces = (valeurs: Partial<AccesPage> = {}): AccesPage => ({
  ...pageFictive().acces!,
  etatCode: 'VALIDE',
  etatLibelle: 'Valide',
  application: '111',
  permissions: [
    { code: 'pages_read_engagement', libelle: 'Lecture des publications', accordee: true },
    { code: 'read_insights', libelle: 'Lecture des statistiques', accordee: true },
  ],
  ...valeurs,
})

const choix = (): ChoixFacebook => ({
  aReconnecter: null,
  pages: [
    { fbPageId: '1', nom: 'Nouvelle', typeCode: null, analyse: true },
    { fbPageId: '2', nom: 'Connue', typeCode: 'NON_ENREGISTREE', analyse: false },
    { fbPageId: '3', nom: 'Enregistrée', typeCode: 'ENREGISTREE', analyse: true },
  ],
  permissions: [
    { code: 'read_insights', libelle: 'Lecture des statistiques', accordee: false },
    { code: 'pages_show_list', libelle: 'Liste des pages', accordee: true },
  ],
})

async function monter(composant: object, chemin: string) {
  const vide = { template: '<div/>' }
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/pages/facebook/:ref', component: vide },
      { path: '/pages/:id', name: 'page', component: vide },
      { path: '/:p(.*)*', component: vide },
    ],
  })
  await router.push(chemin)
  const vue = mount(composant, {
    global: { plugins: [router, i18n], components: { 'font-awesome-icon': FontAwesomeIcon } },
  })
  await flushPromises()
  const bouton = (texte: string) => vue.findAll('button').find((b) => b.text() === texte)
  return { vue, router, bouton }
}

beforeEach(() => {
  vi.restoreAllMocks()
  vi.mocked(rechargerVers).mockReset()
  sessionStorage.clear()
  setActivePinia(createPinia())
  usePagesStore().definir('alice', [pageFictive()])
  vi.spyOn(FacebookService, 'disponible').mockResolvedValue(true)
})

describe('consentement Facebook', () => {
  it('reste caché sans application Meta et garde la saisie du jeton', async () => {
    vi.mocked(FacebookService.disponible).mockResolvedValue(false)
    const { vue, bouton } = await monter(PagesView, '/pages')
    expect(bouton('Continuer avec Facebook')).toBeUndefined()
    expect(vue.find('#page-jeton').exists()).toBe(true)
  })

  it('ouvre Facebook pour un ajout ou pour la page à reconnecter', async () => {
    const demander = vi.spyOn(FacebookService, 'demander').mockResolvedValue('https://meta.test/x')
    const ajout = await monter(PagesView, '/pages')
    await ajout.bouton('Continuer avec Facebook')!.trigger('click')
    await flushPromises()
    expect(demander).toHaveBeenLastCalledWith(undefined)
    expect(rechargerVers).toHaveBeenCalledWith('https://meta.test/x')

    const fiche = await monter(PageView, '/pages/page-1')
    await fiche.bouton('Reconnecter avec Facebook')!.trigger('click')
    expect(demander).toHaveBeenLastCalledWith('page-1')
  })

  it('explique un retour sans suite et ignore une raison inconnue', async () => {
    const refus = await monter(PagesView, '/pages?facebook=refusee')
    expect(refus.vue.text()).toContain('annulée dans Facebook')
    const fiche = await monter(PageView, '/pages/page-1?facebook=autre-page')
    expect(fiche.vue.text()).toContain('Son jeton n’a pas changé')
    const inconnue = await monter(PagesView, '/pages?facebook=toString')
    expect(inconnue.vue.find('[role=alert]').exists()).toBe(false)
  })
})

describe('choix des pages accordées', () => {
  it('ne coche pas une page déjà enregistrée et affiche un bilan par page', async () => {
    vi.spyOn(FacebookService, 'choix').mockResolvedValue(choix())
    vi.spyOn(PageService, 'lister').mockResolvedValue([pageFictive()])
    const confirmer = vi.spyOn(FacebookService, 'confirmer').mockResolvedValue([
      { fbPageId: '1', nom: 'Nouvelle', pageId: 'n1', code: null, message: null },
      { fbPageId: '2', nom: 'Connue', pageId: null, code: 'JETON_SANS_DROIT', message: 'Refus.' },
    ])
    const { vue, router } = await monter(ChoixFacebookView, '/pages/facebook/ref1#_=_')
    expect(router.currentRoute.value.hash).toBe('')
    expect(vue.text()).toContain('Droits non accordés dans Facebook : lecture des statistiques.')
    expect(vue.text()).toContain('ne donne pas accès aux statistiques')
    await vue.get('form').trigger('submit')
    await flushPromises()
    expect(confirmer).toHaveBeenCalledWith('ref1', ['1', '2'])
    expect(vue.text()).toContain('Page enregistrée.')
    expect(vue.text()).toContain('Refus.')
    expect(vue.find('form').exists()).toBe(false)
  })

  it('garde seulement les pages à réessayer après une panne de Meta', async () => {
    vi.spyOn(FacebookService, 'choix').mockResolvedValue(choix())
    vi.spyOn(PageService, 'lister').mockResolvedValue([pageFictive()])
    vi.spyOn(FacebookService, 'confirmer').mockResolvedValue([
      { fbPageId: '1', nom: 'Nouvelle', pageId: 'n1', code: null, message: null },
      { fbPageId: '2', nom: 'Connue', pageId: null, code: 'META_INDISPONIBLE', message: 'Panne.' },
    ])
    const { vue } = await monter(ChoixFacebookView, '/pages/facebook/ref1')
    await vue.get('form').trigger('submit')
    await flushPromises()
    expect(vue.findAll('form input').map((i) => (i.element as HTMLInputElement).value)).toEqual([
      '2',
    ])
  })
})

describe('diagnostic du jeton', () => {
  it('retient la première échéance et prévient quatorze jours avant', () => {
    expect(echeanceDe(acces())).toBeNull()
    expect(echeanceProche(acces())).toBe(false)
    const proche = acces({ dateExpiration: dans(60), dateFinDonnees: dans(13) })
    expect(echeanceDe(proche)).toBe(proche.dateFinDonnees)
    expect(echeanceProche(proche)).toBe(true)
    expect(echeanceProche(acces({ dateFinDonnees: dans(15) }))).toBe(false)
  })

  it('distingue l’absence d’échéance d’une information inconnue', async () => {
    usePagesStore().definir('alice', [
      pageFictive({ acces: acces({ dateFinDonnees: dans(5) }) }),
      pageFictive({ id: 'page-2' }),
    ])
    const complet = await monter(PageView, '/pages/page-1')
    expect(complet.vue.text()).toContain('Aucune échéance annoncée par Meta')
    expect(complet.vue.text()).toContain('Jeton à renouveler')
    expect(complet.vue.text()).toContain('Lecture des statistiques')
    const partiel = await monter(PageView, '/pages/page-2')
    expect(partiel.vue.text()).not.toContain('Aucune échéance')
    expect(partiel.vue.text()).toContain('ne sont pas vérifiés')
  })
})
