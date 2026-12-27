import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute } from 'vue-router'
import { messageErreur } from '@/services/http'
import { FacebookService } from '@/services/FacebookService'
import { rechargerVers } from '@/utils/navigation'

const RAISONS = ['expiree', 'refusee', 'echec', 'indisponible', 'sans-page', 'autre-page']

/** Ouverture du consentement Facebook et explication d'un retour sans suite. */
export function useFacebook() {
  const { t } = useI18n()
  const route = useRoute()
  /** Reste faux si l'application Meta n'est pas configurée : la saisie d'un jeton suffit alors. */
  const disponible = ref(false)
  const enCours = ref(false)
  const erreur = ref<string | null>(null)

  const retour = computed(() => {
    const raison = String(route.query.facebook ?? '')
    return RAISONS.includes(raison) ? t(`facebook.retours.${raison}`) : null
  })

  onMounted(async () => {
    try {
      disponible.value = await FacebookService.disponible()
    } catch {
      disponible.value = false
    }
  })

  /** Quitte Vinany pour Facebook. aReconnecter : page dont le jeton doit être remplacé. */
  async function connecter(aReconnecter?: string) {
    if (enCours.value) return
    enCours.value = true
    erreur.value = null
    try {
      rechargerVers(await FacebookService.demander(aReconnecter))
    } catch (e) {
      erreur.value = messageErreur(e, t('compte.erreurs.serveur'))
      enCours.value = false
    }
  }

  return { disponible, enCours, erreur, retour, connecter }
}
