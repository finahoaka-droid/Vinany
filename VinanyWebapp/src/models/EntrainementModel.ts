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
  descriptionsClasses?: Record<string, string> | null
}

export interface EntrainementResultat {
  message: string
  erreur: string | null
  cibles: CibleResultat[]
}
