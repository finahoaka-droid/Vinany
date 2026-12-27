// @vitest-environment jsdom
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { AxiosError, type AxiosResponse } from 'axios'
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
import PagesView from '@/views/pages/PagesView.vue'
import PageView from '@/views/pages/PageView.vue'
import SelecteurPage from '@/components/page/SelecteurPage.vue'
import { pageFictive } from './pageFictive'

vi.mock('@/utils/navigation', () => ({ rechargerVers: vi.fn() }))
library.add(fas)

const seconde = pageFictive({
  id: 'page-2',
  fbPageId: '654321',
  typeCode: 'NON_ENREGISTREE',
  typeLibelle: 'Non enregistrée',
  nbPublications: 0,
  nbModeles: 0,
  acces: null,
})

const refus = (message: string) =>
  new AxiosError('refus', 'ERR', undefined, null, {
    status: 422,
    data: { message },
  } as AxiosResponse)

async function monter(composant: object, chemin: string) {
  const vide = { template: '<div/>' }
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/pages/:id', name: 'page', component: vide },
      { path: '/donneesFacebookBrutes/:id', name: 'fiche', component: vide },
      { path: '/:p(.*)*', component: vide },
    ],
  })
  await router.push(chemin)
  const vue = mount(composant, {
    global: { plugins: [router, i18n], components: { 'font-awesome-icon': FontAwesomeIcon } },
  })
  return { vue, router }
}

beforeEach(() => {
  vi.restoreAllMocks()
  vi.mocked(rechargerVers).mockReset()
  sessionStorage.clear()
  setActivePinia(createPinia())
  vi.spyOn(FacebookService, 'disponible').mockResolvedValue(false)
})

describe('page active', () => {
  it('garde le choix de l’onglet, par compte, puis la dernière page utilisée', async () => {
    const pages = usePagesStore()
    pages.definir('alice', [pageFictive(), seconde])
    expect(pages.active?.id).toBe('page-1')
    vi.spyOn(PageService, 'activer').mockResolvedValue()
    await pages.choisir('page-2', '/collecte')
    expect(rechargerVers).toHaveBeenCalledWith('/collecte')

    pages.definir('alice', [pageFictive(), seconde])
    expect(pages.active?.id).toBe('page-2')
    pages.definir('bruno', [pageFictive(), seconde])
    expect(pages.active?.id).toBe('page-1')
    pages.definir('alice', [pageFictive()])
    expect(pages.active?.id).toBe('page-1')
    pages.definir('alice', [])
    expect(pages.active).toBeNull()
  })

  it('distingue deux pages du même nom et ferme la fiche d’une autre page', async () => {
    usePagesStore().definir('alice', [pageFictive(), seconde])
    const activer = vi.spyOn(PageService, 'activer').mockResolvedValue()
    const { vue } = await monter(SelecteurPage, '/donneesFacebookBrutes/12')
    await vue.get('button').trigger('click')
    const lignes = vue.findAll('li button')
    expect(lignes.map((l) => l.text())).toEqual([
      'Ma Page (123456)',
      'Ma Page (654321)Non enregistrée',
    ])
    await lignes[1].trigger('click')
    await flushPromises()
    expect(activer).toHaveBeenCalledWith('page-2')
    expect(rechargerVers).toHaveBeenCalledWith('/donneesFacebookBrutes')
  })
})

describe('écrans des pages', () => {
  it('valide la saisie, affiche un refus de Meta puis ouvre la fiche', async () => {
    usePagesStore().definir('alice', [])
    vi.spyOn(PageService, 'lister').mockResolvedValue([seconde])
    const ajouter = vi
      .spyOn(PageService, 'ajouter')
      .mockRejectedValueOnce(refus('Ce jeton a expiré.'))
      .mockResolvedValueOnce(seconde)
    const { vue, router } = await monter(PagesView, '/pages')
    await vue.get('#page-id').setValue('abc')
    await vue.get('form').trigger('submit')
    expect(ajouter).not.toHaveBeenCalled()
    expect(vue.text()).toContain('De 5 à 30 chiffres')

    await vue.get('#page-id').setValue('654321')
    await vue.get('#page-jeton').setValue(' jeton ')
    await vue.get('form').trigger('submit')
    await flushPromises()
    expect(ajouter).toHaveBeenCalledWith('654321', 'jeton')
    expect(vue.text()).toContain('Ce jeton a expiré.')
    await vue.get('form').trigger('submit')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/pages/page-2')
  })

  it('vide le champ après un renouvellement et garde l’état après un échec', async () => {
    usePagesStore().definir('alice', [pageFictive()])
    vi.spyOn(PageService, 'verifier').mockRejectedValueOnce(refus('Contrôle incomplet.'))
    vi.spyOn(PageService, 'enregistrerJeton').mockResolvedValue(pageFictive())
    const { vue } = await monter(PageView, '/pages/page-1')
    const bouton = (texte: string) => vue.findAll('button').find((b) => b.text() === texte)!
    await bouton('Vérifier maintenant').trigger('click')
    await flushPromises()
    expect(vue.text()).toContain('Contrôle incomplet.')
    expect(vue.text()).toContain('Ses droits et son échéance ne sont pas vérifiés.')
    expect(vue.text()).toContain('120 publication(s), 3 modèle(s)')

    const champ = vue.get<HTMLInputElement>('#nouveau-jeton')
    await champ.setValue('neuf')
    await champ.element.form!.dispatchEvent(new Event('submit'))
    await flushPromises()
    expect(champ.element.value).toBe('')
    expect(vue.text()).toContain('Jeton vérifié et enregistré.')
  })

  it('supprime une page seulement après la saisie de son nom', async () => {
    usePagesStore().definir('alice', [pageFictive(), seconde])
    vi.spyOn(PageService, 'lister').mockResolvedValue([pageFictive()])
    const supprimer = vi.spyOn(PageService, 'supprimer').mockResolvedValue()
    const { vue, router } = await monter(PageView, '/pages/page-2')
    const bouton = vue.findAll('button').find((b) => b.text() === 'Supprimer la page')!
    expect(bouton.attributes('disabled')).toBeDefined()
    const champ = vue.get('#page-confirmation')
    await champ.setValue('Ma Page')
    expect(bouton.attributes('disabled')).toBeUndefined()
    await (champ.element as HTMLInputElement).form!.dispatchEvent(new Event('submit'))
    await flushPromises()
    expect(supprimer).toHaveBeenCalledWith('page-2')
    expect(router.currentRoute.value.path).toBe('/pages')
  })

  it('affiche une page inconnue sans planter', async () => {
    usePagesStore().definir('alice', [pageFictive()])
    const { vue } = await monter(PageView, '/pages/inconnue')
    expect(vue.text()).toContain('Page introuvable')
  })
})
