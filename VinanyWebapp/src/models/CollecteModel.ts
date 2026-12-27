export interface CollecteRequest {
  since: string // Format: yyyy-MM-dd
  until: string // Format: yyyy-MM-dd
}

export interface CollecteRapideRequest extends CollecteRequest {
  pageId: string
  accessToken: string
  /** Faux : le jeton est oublié à la fin de la collecte. */
  enregistrer: boolean
}

export interface CollecteLancee {
  rattachementId: string
  executionId: string
}

export interface CollecteResultat {
  nbPublicationsCollectees: number
  nbLignesBrutes: number
  nbLignesEncoded: number
  cheminCsvTrace: string | null
  cheminCsvTraceEncoded: string | null
  since: string
  until: string
  message: string
  erreurApi: string | null
}

export interface CollecteProgression {
  enCours: boolean
  total: number
  actuel: number
  pourcentage: number
  etape:
    | 'EN_ATTENTE'
    | 'CONNEXION_API'
    | 'RECUPERATION_POSTS'
    | 'TRAITEMENT_POSTS'
    | 'ENCODAGE'
    | 'SAUVEGARDE'
    | 'GENERATION_CSV'
    | 'TERMINE'
    | 'ERREUR'
    | string
  message: string
  since: string | null
  until: string | null
  resultat: CollecteResultat | null
  erreur: string | null
  debutTimestamp?: number
  finTimestamp?: number
}

export interface FacebookConnexionInfo {
  id?: string
  name?: string
  error?: {
    message: string
    type?: string
    code?: number
  }
}
