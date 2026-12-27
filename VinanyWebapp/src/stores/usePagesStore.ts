import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { PageService } from '@/services/PageService'
import { definirPageActive } from '@/services/http'
import { rechargerVers } from '@/utils/navigation'
import { nomDePage, type PageFacebook } from '@/models/PageModel'

/** Le choix reste dans l'onglet : deux onglets peuvent travailler sur deux pages. */
const cleOnglet = (compteId: string) => `vinany-page-${compteId}`

export const usePagesStore = defineStore('pages', () => {
  const pages = ref<PageFacebook[]>([])
  const compteId = ref<string | null>(null)
  const activeId = ref<string | null>(null)

  const active = computed(() => pages.value.find((p) => p.id === activeId.value) ?? null)
  const donneesOuvertes = computed(() => active.value?.donneesDisponibles ?? false)

  function definir(compte: string, liste: PageFacebook[]) {
    compteId.value = compte
    pages.value = liste
    const choisie = sessionStorage.getItem(cleOnglet(compte))
    // L'API place la dernière page utilisée en premier.
    activeId.value = (liste.find((p) => p.id === choisie) ?? liste[0])?.id ?? null
    definirPageActive(activeId.value)
  }

  async function charger(compte: string) {
    if (compteId.value !== compte) definir(compte, await PageService.lister())
  }

  async function actualiser() {
    if (compteId.value) definir(compteId.value, await PageService.lister())
  }

  /** Change de page puis recharge : aucun résultat de l'ancienne page ne reste à l'écran. */
  async function choisir(id: string, destination: string) {
    await PageService.activer(id)
    if (compteId.value) sessionStorage.setItem(cleOnglet(compteId.value), id)
    rechargerVers(destination)
  }

  function oublierChoix() {
    if (compteId.value) sessionStorage.removeItem(cleOnglet(compteId.value))
  }

  function remplacer(page: PageFacebook) {
    pages.value = pages.value.map((p) => (p.id === page.id ? page : p))
  }

  async function ajouter(fbPageId: string, jeton: string): Promise<PageFacebook> {
    const page = await PageService.ajouter(fbPageId, jeton)
    await actualiser()
    return page
  }

  async function supprimer(id: string) {
    await PageService.supprimer(id)
    await actualiser()
  }

  /** Nom affiché, complété par l'identifiant Facebook quand deux pages portent le même nom. */
  function libelle(page: PageFacebook): string {
    const nom = nomDePage(page)
    const homonyme = pages.value.some((p) => p.id !== page.id && nomDePage(p) === nom)
    return homonyme ? `${nom} (${page.fbPageId})` : nom
  }

  return {
    pages,
    active,
    donneesOuvertes,
    definir,
    charger,
    actualiser,
    choisir,
    oublierChoix,
    remplacer,
    ajouter,
    supprimer,
    libelle,
  }
})
