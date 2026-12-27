import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute } from 'vue-router'
import { messageErreur } from '@/services/http'
import { usePagesStore } from '@/stores/usePagesStore'

/** Change la page active et rouvre l'écran courant, ou la liste si l'écran décrit un seul élément. */
export function useChangementPage() {
  const { t } = useI18n()
  const route = useRoute()
  const pages = usePagesStore()
  const enCours = ref(false)
  const erreur = ref<string | null>(null)

  function destination(): string {
    const surFiche = Object.keys(route.params).length > 0 && route.name !== 'page'
    return surFiche ? `/${route.path.split('/')[1]}` : route.path
  }

  async function changer(id: string) {
    if (enCours.value || id === pages.active?.id) return
    enCours.value = true
    erreur.value = null
    try {
      await pages.choisir(id, destination())
    } catch (e) {
      erreur.value = messageErreur(e, t('compte.erreurs.serveur'))
      enCours.value = false
    }
  }

  return { enCours, erreur, changer }
}
