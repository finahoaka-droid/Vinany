export interface SuiviEstimation {
  /** Heures après la publication, 0 : avant publication */
  momentHeures: number
  classe: string
  tranche: string | null
  probabilite: number
  fiabilite: string | null
  /** Calculée quand le résultat était déjà stabilisé : exclue du bilan */
  tardive: boolean
  /** Absent tant que le résultat réel n'est pas collecté */
  juste: boolean | null
}

export interface SuiviCible {
  cible: string
  estimations: SuiviEstimation[]
  valeurReelle: number | null
  classeReelle: string | null
}

export interface SuiviPublication {
  fbPostId: string
  /** UTC, sans fuseau */
  datePublication: string
  typePost: string | null
  extrait: string | null
  cibles: SuiviCible[]
}

export interface SuiviBilan {
  cible: string
  momentHeures: number
  nombre: number
  justes: number
}

export interface SuiviResultat {
  enCours: boolean
  dernierReleve: string | null
  avertissement: string | null
  /** Moments d'estimation disponibles, par cible */
  moments: Record<string, number[]>
  bilan: SuiviBilan[]
  publications: SuiviPublication[]
}
