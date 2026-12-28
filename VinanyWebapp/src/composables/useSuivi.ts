import axios from 'axios'
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { SuiviService } from '@/services/SuiviService'
import type { SuiviResultat } from '@/models/SuiviModel'

const DELAI_RELECTURE_MS = 3000

export function useSuivi() {
  const suivi = ref<SuiviResultat | null>(null)
  const isLoading = ref(false)
  const erreur = ref<string | null>(null)
  let minuterie: ReturnType<typeof setTimeout> | undefined
  let actif = true

  async function executer(appel: () => Promise<SuiviResultat>) {
    clearTimeout(minuterie)
    isLoading.value = true
    try {
      const resultat = await appel()
      if (!actif) return
      suivi.value = resultat
      erreur.value = null
      if (resultat.enCours) minuterie = setTimeout(charger, DELAI_RELECTURE_MS)
    } catch (err) {
      erreur.value =
        (axios.isAxiosError(err) && err.response?.data?.message) ||
        'Le suivi est indisponible. Vérifier que le serveur répond.'
    } finally {
      isLoading.value = false
    }
  }

  const charger = () => executer(SuiviService.lire)
  const relever = () => executer(SuiviService.relever)

  onMounted(charger)
  onBeforeUnmount(() => {
    actif = false
    clearTimeout(minuterie)
  })

  return { suivi, isLoading, erreur, charger, relever }
}
