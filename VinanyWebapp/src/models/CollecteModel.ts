export interface CollecteRequest {
  since: string // Format: yyyy-MM-dd
  until: string // Format: yyyy-MM-dd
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

/** Configuration de la page Facebook, telle que l'API la renvoie (token masqué). */
export interface ConfigurationFacebookInfo {
  configuree: boolean
  source: 'INTERFACE' | 'ENVIRONNEMENT' | 'AUCUNE'
  pageId: string | null
  nomPage: string | null
  tokenApercu: string | null
  dateModification: string | null
}

/** Identifiant et token saisis dans la page Collecte. */
export interface ConfigurationFacebookRequest {
  pageId: string
  accessToken: string
}
