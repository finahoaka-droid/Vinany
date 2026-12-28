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
  /** Heures après la publication, 0 : avant publication */
  momentHeures?: number
  /** Part des prédictions qui confondent faible et élevé (en %) */
  erreursGraves?: number | null
  gainPremieresHeures?: number | null
  margeGain?: number | null
}

export interface EntrainementResultat {
  message: string
  erreur: string | null
  cibles: CibleResultat[]
  /** Modèles à 3 h et 24 h, `stocke` faux sans gain suffisant */
  suivi?: CibleResultat[]
}
