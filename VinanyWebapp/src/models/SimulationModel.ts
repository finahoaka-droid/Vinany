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
  /** Texte du brouillon, absent s'il n'a pas été saisi */
  message?: string
  /** La vidéo sera publiée en reel */
  reel: boolean
  /** Une publicité payante est prévue */
  sponsorisee: boolean
}

export interface PredictionDetail {
  cible: string
  applicable: boolean
  classePredite: string
  probabilite: number // en %
  fiabilite:
    | 'FIABLE'
    | 'A_CONFIRMER'
    | 'NON_FIABLE'
    | 'INSUFFISANT'
    | 'NON_APPLICABLE'
    | 'INCONNUE'
    | string
  avertissement: string
  probabilitesParClasse: Record<string, number> // Map classe -> %
  /** Tranche de chaque classe au niveau actuel de la page, ex. { faible: "0 à 52 réactions" } */
  reperes?: Record<string, string> | null
  /** ELEVEE si la probabilité est aussi nette que les prédictions les plus sûres du passé */
  confiance?: 'ELEVEE' | 'MODEREE' | null
  /** Part des prédictions passées de même confiance qui étaient justes (en %) */
  tauxReussite?: number | null
}

export interface SimulationResultat {
  message: string
  erreur: string | null
  /** Mise en garde si le niveau récent de la page est inconnu ou trop ancien */
  avertissementNiveau?: string | null
  reactions: PredictionDetail | null
  commentaires: PredictionDetail | null
  vues: PredictionDetail | null
}
