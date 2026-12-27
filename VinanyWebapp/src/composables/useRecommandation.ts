import { ref, reactive, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { codeErreur, messageErreur } from '@/services/http'
import { RecommandationService } from '@/services/RecommandationService'
import type {
  ObjectifCible,
  RecommandationRequest,
  RecommandationResultat,
  RecommandationMode,
} from '@/models/RecommandationModel'
import type { SimulationRequest } from '@/models/SimulationModel'
import { libelleClasse } from '@/utils/classes'

export function useRecommandation() {
  const { t } = useI18n()
  const isLoading = ref(false)
  const resultat = ref<RecommandationResultat | null>(null)
  const erreur = ref<string | null>(null)

  const mode = ref<RecommandationMode>('RECOMMANDER')

  /** Classes et modèles affichés. Le calcul reprend ces modèles, même si un entraînement a lieu entre-temps. */
  const objectifs = ref<Record<string, ObjectifCible>>({})
  const objectifsIllisibles = ref(false)

  async function chargerObjectifs() {
    objectifsIllisibles.value = false
    try {
      objectifs.value = await RecommandationService.getObjectifs()
      for (const cible of Object.keys(cibles)) {
        if (!objectifs.value[cible]?.classes.includes(cibles[cible] ?? '')) cibles[cible] = ''
      }
    } catch {
      objectifsIllisibles.value = true
    }
  }

  onMounted(chargerObjectifs)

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
  })

  /** Construit la requête à envoyer */
  function buildRequest(): RecommandationRequest {
    // Filtre les cibles vides
    const ciblesFiltered: Record<string, string> = {}
    Object.entries(cibles).forEach(([k, v]) => {
      if (v && v.trim()) ciblesFiltered[k] = v.trim()
    })

    const modelesParCible: Record<string, number> = {}
    for (const cible of Object.keys(ciblesFiltered)) {
      const modele = objectifs.value[cible]?.modele
      if (modele) modelesParCible[cible] = modele.id
    }

    const req: RecommandationRequest = {
      mode: mode.value,
      cibles: ciblesFiltered,
      modelesParCible,
    }
    if (mode.value === 'SUGGERER') {
      req.brouillon = { ...brouillon }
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
    } catch (err) {
      if ((await codeErreur(err)) === 'MODELE_INTROUVABLE') {
        await chargerObjectifs()
        erreur.value = t('recommandation.objectifsRecharges')
      } else {
        erreur.value = messageErreur(err, t('recommandation.echec'))
      }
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
    const description = objectifs.value[cible]?.descriptions[classe]
    const nom = libelleClasse(classe)
    return description ? `${nom} (${description})` : nom
  }

  return {
    isLoading,
    resultat,
    erreur,
    mode,
    cibles,
    objectifs,
    objectifsIllisibles,
    chargerObjectifs,
    brouillon,
    lancer,
    reset,
    classeLabel,
  }
}
