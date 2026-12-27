import { reactive, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { messageErreur } from '@/services/http'
import { IDENTIFIANT_VALIDE, MOT_DE_PASSE_MIN } from '@/models/CompteModel'

/** État commun aux formulaires de compte : erreurs par champ, erreur générale et envoi en cours. */
export function useFormulaireCompte() {
  const { t } = useI18n()
  const enCours = ref(false)
  const erreur = ref<string | null>(null)
  const violations = reactive<Record<string, string | undefined>>({})

  /** Retient la première règle non respectée de chaque champ. Renvoie true si tout est conforme. */
  function valider(regles: Record<string, string | undefined>): boolean {
    Object.keys(violations).forEach((champ) => delete violations[champ])
    Object.assign(violations, regles)
    erreur.value = null
    return Object.values(regles).every((v) => !v)
  }

  const requis = (valeur: string) => (valeur ? undefined : t('compte.erreurs.requis'))

  const identifiantValide = (valeur: string) =>
    IDENTIFIANT_VALIDE.test(valeur.trim().toLowerCase())
      ? undefined
      : t('compte.erreurs.identifiant')

  const nouveauMotDePasseValide = (valeur: string) =>
    valeur.length >= MOT_DE_PASSE_MIN
      ? undefined
      : t('compte.erreurs.longueur', { min: MOT_DE_PASSE_MIN })

  const confirmationValide = (valeur: string, confirmation: string) =>
    valeur === confirmation ? undefined : t('compte.erreurs.confirmation')

  async function envoyer(action: () => Promise<unknown>): Promise<boolean> {
    if (enCours.value) return false
    enCours.value = true
    try {
      await action()
      return true
    } catch (e) {
      erreur.value = messageErreur(e, t('compte.erreurs.serveur'))
      return false
    } finally {
      enCours.value = false
    }
  }

  return {
    enCours,
    erreur,
    violations,
    valider,
    requis,
    identifiantValide,
    nouveauMotDePasseValide,
    confirmationValide,
    envoyer,
  }
}
