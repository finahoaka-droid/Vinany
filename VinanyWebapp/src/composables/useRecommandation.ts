import { ref, reactive, watch, onMounted } from 'vue'
import { RecommandationService } from '@/services/RecommandationService'
import type {
  RecommandationRequest,
  RecommandationResultat,
  RecommandationMode,
} from '@/models/RecommandationModel'
import type { SimulationRequest } from '@/models/SimulationModel'
import { libelleClasse } from '@/utils/classes'
import { analyserTexte, avecTexte } from '@/utils/texte'

/** Classes disponibles par cible (alimentées lors du premier appel ou en dur) */
export const CLASSES_PAR_CIBLE: Record<string, string[]> = {
  reactions_classe: [], // calculées dynamiquement par les modèles – laissées vides
  commentaires_classe: [],
  vues_classe: [],
}

export function useRecommandation() {
  const isLoading = ref(false)
  const resultat = ref<RecommandationResultat | null>(null)
  const erreur = ref<string | null>(null)

  const mode = ref<RecommandationMode>('RECOMMANDER')

  const classesDisponibles = reactive<Record<string, string[]>>({
    reactions_classe: [],
    commentaires_classe: [],
    vues_classe: [],
  })

  /** Ce que contient chaque classe, pour chaque cible (d'après les derniers modèles entraînés). */
  const descriptionsClasses = reactive<Record<string, Record<string, string>>>({})

  onMounted(async () => {
    try {
      Object.assign(descriptionsClasses, await RecommandationService.getDescriptionsClasses())
    } catch {
      // Les descriptions sont facultatives : on affiche simplement les noms des classes
    }
    try {
      const data = await RecommandationService.getClasses()
      if (data.reactions_classe?.length) classesDisponibles.reactions_classe = data.reactions_classe
      if (data.commentaires_classe?.length)
        classesDisponibles.commentaires_classe = data.commentaires_classe
      if (data.vues_classe?.length) classesDisponibles.vues_classe = data.vues_classe
    } catch {
      // Fallback silencieux si les modèles ne sont pas encore entraînés
    }
  })

  // Classes cibles choisies par l'utilisateur
  const cibles = reactive<Record<string, string>>({
    reactions_classe: '',
    commentaires_classe: '',
    vues_classe: '',
  })

  // Brouillon pour le mode SUGGERER (réutilise la même structure que SimulationRequest)
  const brouillon = reactive<SimulationRequest>({
    typePost: 'photo',
    longueurMessage: 120,
    nbHashtags: 2,
    nbTags: 0,
    contientLienExterne: false,
    contientEmoji: true,
    contientQuestion: false,
    ratioImage: '1:1',
    nbPhotosAlbum: 2,
    dureeVideo: 30,
    longueurTitreVideo: 15,
    jourSemaine: 'lundi',
    heurePublication: 12,
    joursDepuisDernierPost: 1,
    nbPosts7j: 3,
    nbPosts30j: 12,
    reel: false,
    sponsorisee: false,
  })

  /** Texte du brouillon : ses mesures suivent la saisie, comme dans la simulation. */
  const texteMessage = ref('')
  watch(texteMessage, (texte) => analyserTexte(brouillon, texte || ''))

  /** Construit la requête à envoyer */
  function buildRequest(): RecommandationRequest {
    // Filtre les cibles vides
    const ciblesFiltered: Record<string, string> = {}
    Object.entries(cibles).forEach(([k, v]) => {
      if (v && v.trim()) ciblesFiltered[k] = v.trim()
    })

    const req: RecommandationRequest = {
      mode: mode.value,
      cibles: ciblesFiltered,
    }
    if (mode.value === 'SUGGERER') {
      req.brouillon = avecTexte(brouillon, texteMessage.value || '')
    }
    return req
  }

  async function lancer() {
    isLoading.value = true
    erreur.value = null
    resultat.value = null

    try {
      const req = buildRequest()
      if (Object.keys(req.cibles).length === 0) {
        erreur.value = 'Veuillez choisir au moins une classe cible.'
        return
      }
      const res =
        mode.value === 'SUGGERER'
          ? await RecommandationService.suggerer(req)
          : await RecommandationService.recommander(req)
      resultat.value = res
      if (res.erreur) erreur.value = res.erreur
    } catch (err: any) {
      erreur.value =
        err?.response?.data?.message || err?.message || 'Erreur lors du calcul des recommandations.'
    } finally {
      isLoading.value = false
    }
  }

  function reset() {
    resultat.value = null
    erreur.value = null
  }

  /** Libellé lisible d'une classe */
  function classeLabel(cible: string, classe: string): string {
    if (!classe) return '—'
    const description = descriptionsClasses[cible]?.[classe]
    const nom = libelleClasse(classe)
    return description ? `${nom} (${description})` : nom
  }

  return {
    isLoading,
    resultat,
    erreur,
    mode,
    cibles,
    classesDisponibles,
    descriptionsClasses,
    brouillon,
    texteMessage,
    lancer,
    reset,
    classeLabel,
  }
}
