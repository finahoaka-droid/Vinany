import type { SimulationRequest } from './SimulationModel'

// ── Requête ──────────────────────────────────────────────────────────────────

export type RecommandationMode = 'RECOMMANDER' | 'SUGGERER'

export interface RecommandationRequest {
  mode: RecommandationMode
  /** cible -> classe voulue, ex: { reactions_classe: 'eleve', commentaires_classe: 'eleve' } */
  cibles: Record<string, string>
  /** Brouillon de publication (requis uniquement pour le mode SUGGERER) */
  brouillon?: SimulationRequest
}

// ── Réponse ───────────────────────────────────────────────────────────────────

export interface GroupeStat {
  dimension: string
  valeur: string
  n: number
  succes: number
  taux: number
  bas: number
  haut: number
  suffisant: boolean
  note: string
}

export interface ProfilRecommande {
  rang: number
  scoreConjoint: number
  profil: Record<string, string>
  confidences: Record<string, number>
}

export interface SuggestionItem {
  feature: string
  valeurProposee: string
  texte: string
  scoreApres: number
  gain: number
  utile: boolean
}

export interface RecommandationResultat {
  message: string | null
  erreur: string | null
  /** Mise en garde si le niveau récent de la page est inconnu ou trop ancien */
  avertissementNiveau?: string | null

  // Support statistique
  totalObservations: number
  correspondances: number
  tauxGlobal: number
  supportInsuffisant: boolean
  groupes: GroupeStat[]

  // Mode RECOMMANDER
  profilsRecommandes: ProfilRecommande[] | null

  // Mode SUGGERER
  scoreActuel: number | null
  scoreReference: number | null
  probasActuelles: Record<string, number> | null
  suggestions: SuggestionItem[] | null
  scoreAmeliore: number | null
  probasAmeliorees: Record<string, number> | null
}
