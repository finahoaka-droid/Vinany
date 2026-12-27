import type { VersionModele } from './VersionModele'

export interface SimulationRequest {
  typePost: 'photo' | 'album' | 'video' | 'lien' | 'evenement' | 'texte' | string
  longueurMessage: number
  nbHashtags: number
  nbTags: number
  contientLienExterne: boolean
  contientEmoji: boolean
  contientQuestion: boolean
  ratioImage: string
  nbPhotosAlbum?: number
  dureeVideo?: number
  longueurTitreVideo?: number
  jourSemaine:
    | 'lundi'
    | 'mardi'
    | 'mercredi'
    | 'jeudi'
    | 'vendredi'
    | 'samedi'
    | 'dimanche'
    | string
  heurePublication: number
  joursDepuisDernierPost: number
  nbPosts7j: number
  nbPosts30j: number
  /** Version voulue par cible. Une cible absente suit le dernier modèle. */
  modelesParCible?: Record<string, number>
}

export interface PredictionDetail {
  cible: string
  applicable: boolean
  classePredite: string
  probabilite: number // en %
  fiabilite: 'FIABLE' | 'NON_FIABLE' | 'INSUFFISANT' | 'NON_APPLICABLE' | 'INCONNUE' | string
  avertissement: string
  probabilitesParClasse: Record<string, number> // Map classe -> %
  /** Repères chiffrés de chaque classe (réactions et vues), ex. { faible: "moins de 14 réactions" } */
  reperes?: Record<string, string> | null
  /** Version utilisée, absente si la cible n'a pas de modèle */
  modele?: VersionModele | null
}

export interface SimulationResultat {
  message: string
  erreur: string | null
  reactions: PredictionDetail | null
  commentaires: PredictionDetail | null
  vues: PredictionDetail | null
}
