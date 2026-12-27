import { ref, onMounted, onUnmounted, computed } from 'vue'
import { CollecteService } from '@/services/CollecteService'
import type {
  CollecteProgression,
  CollecteResultat,
  FacebookConnexionInfo,
} from '@/models/CollecteModel'

/**
 * @param jetonEnregistre faux pour une page sans jeton : la connexion à Meta n'est pas testée.
 * @param pageActive faux tant que le compte n'a pas de page : il n'y a aucune progression à lire.
 */
export function useCollecte(jetonEnregistre: () => boolean, pageActive: () => boolean) {
  // Formulaire de dates (format yyyy-MM-dd)
  const today = new Date().toISOString().slice(0, 10)
  const oneYearAgo = new Date(Date.now() - 365 * 24 * 60 * 60 * 1000).toISOString().slice(0, 10)

  const since = ref<string>('2024-11-11')
  const until = ref<string>(today)

  const isLoading = ref<boolean>(false)
  const isTestingConnexion = ref<boolean>(false)
  const connexionInfo = ref<FacebookConnexionInfo | null>(null)
  const connexionError = ref<string | null>(null)

  const progression = ref<CollecteProgression>({
    enCours: false,
    total: 0,
    actuel: 0,
    pourcentage: 0,
    etape: 'EN_ATTENTE',
    message: 'Prêt à démarrer la collecte',
    since: null,
    until: null,
    resultat: null,
    erreur: null,
  })

  const resultat = ref<CollecteResultat | null>(null)
  const erreur = ref<string | null>(null)

  let pollingTimer: ReturnType<typeof setInterval> | null = null

  const isEnCours = computed(() => progression.value.enCours || isLoading.value)

  const progressionTexte = computed(() => {
    if (progression.value.total > 0) {
      return `${progression.value.actuel}/${progression.value.total} publications`
    }
    return progression.value.message || 'En attente...'
  })

  const pourcentage = computed(() => {
    if (progression.value.total > 0) {
      return Math.min(
        100,
        Math.round((progression.value.actuel / progression.value.total) * 1000) / 10,
      )
    }
    return progression.value.pourcentage || 0
  })

  // Vérifier la connexion Facebook au chargement
  async function testerConnexion() {
    isTestingConnexion.value = true
    connexionError.value = null
    connexionInfo.value = null

    try {
      const res = await CollecteService.testConnexion()
      if (res.error) {
        connexionError.value = res.error.message || 'Token Facebook invalide ou expiré'
      } else {
        connexionInfo.value = res
      }
    } catch (err: any) {
      connexionError.value =
        err?.response?.data?.message || err?.message || 'Erreur lors du test de connexion'
    } finally {
      isTestingConnexion.value = false
    }
  }

  // Interroger la progression courante
  async function verifierProgression() {
    try {
      const p = await CollecteService.getProgression()
      progression.value = p

      if (p.resultat) {
        resultat.value = p.resultat
      }
      if (p.erreur) {
        erreur.value = p.erreur
      }

      // Si la collecte s'est terminée ou a échoué, on arrête le polling
      if (!p.enCours && pollingTimer) {
        arreterPolling()
        isLoading.value = false
      }
    } catch (err) {
      console.warn('[useCollecte] Erreur interrogation progression:', err)
    }
  }

  function demarrerPolling() {
    arreterPolling()
    pollingTimer = setInterval(verifierProgression, 600)
  }

  function arreterPolling() {
    if (pollingTimer) {
      clearInterval(pollingTimer)
      pollingTimer = null
    }
  }

  // Lancer la collecte
  async function commencerCollecte() {
    if (!since.value || !until.value) {
      erreur.value = 'Veuillez saisir une date de début et une date de fin.'
      return
    }

    if (since.value > until.value) {
      erreur.value = 'La date de début doit être antérieure ou égale à la date de fin.'
      return
    }

    erreur.value = null
    resultat.value = null
    isLoading.value = true

    try {
      // Démarre la collecte asynchrone côté backend
      const progInitiale = await CollecteService.lancerCollecteAsync({
        since: since.value,
        until: until.value,
      })
      progression.value = progInitiale

      // Commence le polling en temps réel
      demarrerPolling()
    } catch (err: any) {
      isLoading.value = false
      erreur.value =
        err?.response?.data?.message ||
        err?.message ||
        'Impossible de démarrer la collecte Facebook.'
    }
  }

  // Réinitialiser l'état
  async function reinitialiser() {
    arreterPolling()
    isLoading.value = false
    erreur.value = null
    resultat.value = null
    try {
      progression.value = await CollecteService.reinitialiser()
    } catch {
      progression.value = {
        enCours: false,
        total: 0,
        actuel: 0,
        pourcentage: 0,
        etape: 'EN_ATTENTE',
        message: 'Prêt à démarrer la collecte',
        since: null,
        until: null,
        resultat: null,
        erreur: null,
      }
    }
  }

  // Préréglages de dates
  function setPeriode(jours: number) {
    const end = new Date()
    const start = new Date(end.getTime() - jours * 24 * 60 * 60 * 1000)
    since.value = start.toISOString().slice(0, 10)
    until.value = end.toISOString().slice(0, 10)
  }

  function setPeriodeDefaut() {
    since.value = '2024-11-11'
    until.value = '2026-10-28'
  }

  onMounted(() => {
    if (!pageActive()) return
    // Vérifie l'état au montage (au cas où une collecte tourne déjà)
    verifierProgression().then(() => {
      if (progression.value.enCours) {
        isLoading.value = true
        demarrerPolling()
      }
    })
    if (jetonEnregistre()) testerConnexion()
  })

  onUnmounted(() => {
    arreterPolling()
  })

  return {
    since,
    until,
    isLoading,
    isEnCours,
    isTestingConnexion,
    connexionInfo,
    connexionError,
    progression,
    progressionTexte,
    pourcentage,
    resultat,
    erreur,
    testerConnexion,
    commencerCollecte,
    reinitialiser,
    setPeriode,
    setPeriodeDefaut,
  }
}
