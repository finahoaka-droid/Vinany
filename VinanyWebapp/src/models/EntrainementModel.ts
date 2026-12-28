/**
 * Résultat de l'évaluation et de l'entraînement pour une variable cible donnée.
 */
export interface CibleResultat {
  cible: string
  verdict: 'FIABLE' | 'A_CONFIRMER' | 'NON_FIABLE' | 'INSUFFISANT' | 'ERREUR' | string
  modele: string
  accuracy: number | null
  baseline: number | null
  nbInstances: number | null
  /** Mesure sur les derniers mois, gardés hors de l'entraînement (absente sans test final) */
  nbTestFinal?: number | null
  accuracyTestFinal?: number | null
  baselineTestFinal?: number | null
  margeTestFinal?: number | null
  resume: string
  stocke: boolean
  nomModeleDb: string | null
  descriptionsClasses?: Record<string, string> | null
}

export interface EntrainementResultat {
  message: string
  erreur: string | null
  cibles: CibleResultat[]
}
