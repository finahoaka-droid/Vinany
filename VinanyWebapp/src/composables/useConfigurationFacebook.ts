import { ref, onMounted } from 'vue'
import axios from 'axios'
import { CollecteService } from '@/services/CollecteService'
import type { ConfigurationFacebookInfo } from '@/models/CollecteModel'

/**
 * Saisie de l'identifiant et du token de la Page depuis la page Collecte.
 * Le token saisi n'est gardé que le temps de l'envoi : le champ est vidé après enregistrement.
 */
/** Message lisible : celui du backend (ex. token refusé par Meta) sinon celui de l'erreur. */
function messageErreur(err: unknown, defaut: string): string {
  if (axios.isAxiosError(err)) {
    const data = err.response?.data as { message?: string } | undefined
    return data?.message || err.message || defaut
  }
  return err instanceof Error ? err.message : defaut
}

export function useConfigurationFacebook(onEnregistree?: () => void) {
  const info = ref<ConfigurationFacebookInfo | null>(null)
  const pageId = ref<string>('')
  const accessToken = ref<string>('')

  const isChargement = ref<boolean>(false)
  const isEnregistrement = ref<boolean>(false)
  const erreur = ref<string | null>(null)
  const succes = ref<string | null>(null)

  async function charger() {
    isChargement.value = true
    try {
      info.value = await CollecteService.getConfiguration()
      if (info.value.pageId && !pageId.value) pageId.value = info.value.pageId
    } catch (err) {
      erreur.value = messageErreur(err, 'Impossible de lire la configuration.')
    } finally {
      isChargement.value = false
    }
  }

  async function enregistrer() {
    erreur.value = null
    succes.value = null

    const id = pageId.value.trim()
    const token = accessToken.value.trim()
    if (!/^\d{5,30}$/.test(id)) {
      erreur.value = "L'identifiant de la Page ne contient que des chiffres (champ id, étape 7)."
      return
    }
    if (!token) {
      erreur.value = 'Collez le token de la Page (champ access_token, étape 7).'
      return
    }

    isEnregistrement.value = true
    try {
      info.value = await CollecteService.enregistrerConfiguration({
        pageId: id,
        accessToken: token,
      })
      accessToken.value = ''
      succes.value = info.value.nomPage
        ? `Configuration enregistrée : ${info.value.nomPage}`
        : 'Configuration enregistrée.'
      onEnregistree?.()
    } catch (err) {
      erreur.value = messageErreur(err, "Impossible d'enregistrer la configuration.")
    } finally {
      isEnregistrement.value = false
    }
  }

  onMounted(charger)

  return {
    info,
    pageId,
    accessToken,
    isChargement,
    isEnregistrement,
    erreur,
    succes,
    charger,
    enregistrer,
  }
}
