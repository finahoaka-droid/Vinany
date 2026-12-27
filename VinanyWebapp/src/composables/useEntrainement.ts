import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { EntrainementService } from '@/services/EntrainementService'
import { messageErreur } from '@/services/http'
import type { EntrainementProgression, EntrainementResultat } from '@/models/EntrainementModel'
import type { Tone } from '@/utils/tone'

const INTERVALLE = 1000

export function useEntrainement() {
  const { t } = useI18n()
  const demande = ref(false)
  const progression = ref<EntrainementProgression | null>(null)
  const historique = ref<EntrainementProgression[]>([])
  const resultat = ref<EntrainementResultat | null>(null)
  /** Entraînement dont le rapport est affiché. */
  const affiche = ref<string | null>(null)
  const erreur = ref<string | null>(null)
  const expandedResumes = ref<Record<string, boolean>>({})
  const isLoading = computed(() => demande.value || !!progression.value?.enCours)

  let minuteur: ReturnType<typeof setTimeout> | null = null
  let quitte = false

  async function lancerEntrainement() {
    if (isLoading.value) return
    demande.value = true
    erreur.value = null
    try {
      recevoir(await EntrainementService.lancer())
    } catch (e) {
      erreur.value = messageErreur(e, t('entrainement.lancementImpossible'))
      // Une tâche lancée ailleurs peut être la cause du refus.
      await suivre()
    } finally {
      demande.value = false
    }
  }

  /** Lit l'état, puis recommence tant que la tâche tourne. Une lecture ratée est retentée. */
  async function suivre() {
    try {
      recevoir(await EntrainementService.getProgression())
    } catch {
      if (progression.value?.enCours) programmer()
    }
  }

  function recevoir(etat: EntrainementProgression) {
    const venaitDeTourner = progression.value?.enCours
    progression.value = etat
    if (etat.enCours) {
      programmer()
      return
    }
    if (etat.erreur) erreur.value = etat.erreur
    if (etat.resultat) voir(etat)
    if (venaitDeTourner) chargerHistorique()
  }

  function programmer() {
    if (minuteur) clearTimeout(minuteur)
    if (!quitte) minuteur = setTimeout(suivre, INTERVALLE)
  }

  function voir(entrainement: EntrainementProgression) {
    resultat.value = entrainement.resultat
    affiche.value = entrainement.executionId
    expandedResumes.value = {}
  }

  async function chargerHistorique() {
    try {
      historique.value = await EntrainementService.getHistorique()
    } catch {
      // L'historique est facultatif : le dernier rapport reste affiché.
    }
  }

  onMounted(async () => {
    await Promise.all([suivre(), chargerHistorique()])
    // Après un échec ou pendant un calcul, le dernier rapport valable reste consultable.
    const dernier = historique.value.find((e) => e.resultat)
    if (!resultat.value && dernier) voir(dernier)
  })

  onUnmounted(() => {
    quitte = true
    if (minuteur) clearTimeout(minuteur)
  })

  function toggleResume(cible: string) {
    expandedResumes.value[cible] = !expandedResumes.value[cible]
  }

  function formatCibleLabel(cible: string): string {
    switch (cible) {
      case 'reactions_classe':
        return 'Réactions'
      case 'commentaires_classe':
        return 'Commentaires'
      case 'vues_classe':
        return 'Vues'
      default:
        return cible
    }
  }

  function formatCibleDescription(cible: string): string {
    switch (cible) {
      case 'reactions_classe':
        return "Classification en deux classes de réactions : faible (jusqu'à la médiane des posts) ou élevé (au-dessus)."
      case 'commentaires_classe':
        return 'Classification en deux classes de commentaires : faible ou élevé, séparées par la médiane des posts qui ont au moins un commentaire.'
      case 'vues_classe':
        return 'Mesure réservée aux vidéos et aux albums. Tranches de vues faible, moyen et élevé, définies par les seuils de 33 % et 66 %.'
      default:
        return 'Variable cible analysée par régression/classification.'
    }
  }

  function formatCibleIcon(cible: string): string {
    switch (cible) {
      case 'reactions_classe':
        return 'fas fa-heart'
      case 'commentaires_classe':
        return 'fas fa-comments'
      case 'vues_classe':
        return 'fas fa-eye'
      default:
        return 'fas fa-bullseye'
    }
  }

  function formatCibleTone(cible: string): Tone {
    switch (cible) {
      case 'reactions_classe':
        return 'error'
      case 'commentaires_classe':
        return 'primary'
      case 'vues_classe':
        return 'accent'
      default:
        return 'neutral'
    }
  }

  function getVerdictTone(verdict: string): Tone {
    switch (verdict) {
      case 'FIABLE':
        return 'success'
      case 'NON_FIABLE':
        return 'warning'
      case 'INSUFFISANT':
        return 'info'
      case 'ERREUR':
        return 'error'
      default:
        return 'neutral'
    }
  }

  function getVerdictIcon(verdict: string): string {
    switch (verdict) {
      case 'FIABLE':
        return 'fas fa-check'
      case 'NON_FIABLE':
        return 'fas fa-triangle-exclamation'
      case 'INSUFFISANT':
        return 'fas fa-circle-info'
      default:
        return 'fas fa-xmark'
    }
  }

  function getVerdictLabel(verdict: string): string {
    switch (verdict) {
      case 'FIABLE':
        return 'FIABLE'
      case 'NON_FIABLE':
        return 'NON FIABLE'
      case 'INSUFFISANT':
        return 'DONNÉES INSUFFISANTES'
      case 'ERREUR':
        return 'ERREUR'
      default:
        return verdict
    }
  }

  return {
    isLoading,
    progression,
    historique,
    affiche,
    voir,
    resultat,
    erreur,
    expandedResumes,
    lancerEntrainement,
    toggleResume,
    formatCibleLabel,
    formatCibleDescription,
    formatCibleIcon,
    formatCibleTone,
    getVerdictTone,
    getVerdictIcon,
    getVerdictLabel,
  }
}
