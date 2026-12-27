/**
 * Résultat de l'évaluation et de l'entraînement pour une variable cible donnée.
 */
export interface CibleResultat {
  cible: string
  verdict: 'FIABLE' | 'NON_FIABLE' | 'INSUFFISANT' | 'ERREUR' | string
  modele: string
  accuracy: number | null
  baseline: number | null
  nbInstances: number | null
  resume: string
  stocke: boolean
  nomModeleDb: string | null
  modeleId?: number | null
  descriptionsClasses?: Record<string, string> | null
}

export interface EntrainementResultat {
  message: string
  erreur: string | null
  cibles: CibleResultat[]
  nbPublications?: number | null
  premierePublication?: string | null
  dernierePublication?: string | null
}

/** État d'un entraînement de la page active. */
export interface EntrainementProgression {
  executionId: string | null
  etat: 'EN_ATTENTE' | 'EN_COURS' | 'TERMINE' | 'PARTIEL' | 'ERREUR' | null
  enCours: boolean
  actuel: number
  total: number
  message: string
  dateCreation: string | null
  dateFin: string | null
  resultat: EntrainementResultat | null
  erreur: string | null
}
