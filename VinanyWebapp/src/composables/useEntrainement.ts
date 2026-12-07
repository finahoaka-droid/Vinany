import { ref, onMounted } from 'vue'
import { EntrainementService } from '@/services/EntrainementService'
import type { EntrainementResultat } from '@/models/EntrainementModel'
import type { Tone } from '@/utils/tone'

export function useEntrainement() {
  const isLoading = ref<boolean>(false)
  const resultat = ref<EntrainementResultat | null>(null)
  const erreur = ref<string | null>(null)
  const expandedResumes = ref<Record<string, boolean>>({})

  async function lancerEntrainement() {
    isLoading.value = true
    erreur.value = null
    resultat.value = null

    try {
      const res = await EntrainementService.lancerEntrainement()
      resultat.value = res
      if (res.erreur) {
        erreur.value = res.erreur
      }
    } catch (err: any) {
      erreur.value =
        err?.response?.data?.message ||
        err?.message ||
        "Une erreur est survenue lors du lancement de l'entraînement."
    } finally {
      isLoading.value = false
    }
  }

  async function chargerDernierResultat() {
    try {
      const dernier = await EntrainementService.getDernierResultat()
      if (dernier && dernier.cibles && dernier.cibles.length > 0) {
        resultat.value = dernier
      }
    } catch {
      // Ignorer si aucun résultat préalable
    }
  }

  function toggleResume(cible: string) {
    expandedResumes.value[cible] = !expandedResumes.value[cible]
  }

  function formatCibleLabel(cible: string): string {
    switch (cible) {
      case 'reactions_classe':
        return 'Réactions (J’aime, Love, etc.)'
      case 'commentaires_classe':
        return 'Commentaires'
      case 'vues_classe':
        return 'Vues (Vidéos & Albums)'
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
        return 'FIABLE (Modèle retenu)'
      case 'NON_FIABLE':
        return 'NON FIABLE (Non supérieur au hasard)'
      case 'INSUFFISANT':
        return 'DONNÉES INSUFFISANTES'
      case 'ERREUR':
        return 'ERREUR'
      default:
        return verdict
    }
  }

  onMounted(() => {
    chargerDernierResultat()
  })

  return {
    isLoading,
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
