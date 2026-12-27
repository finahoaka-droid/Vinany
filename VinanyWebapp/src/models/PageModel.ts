export interface AccesPage {
  etatCode: 'VALIDE' | 'PARTIEL' | 'EXPIRE' | 'REVOQUE' | 'DROIT_MANQUANT' | string
  etatLibelle: string
  /** Dernière réponse de Meta sur ce jeton. */
  dateControle: string | null
  dateExpiration: string | null
}

/** Page Facebook rattachée au compte connecté. L'API ne renvoie jamais son jeton. */
export interface PageFacebook {
  id: string
  fbPageId: string
  nomOfficiel: string | null
  alias: string | null
  typeCode: 'NON_ENREGISTREE' | 'ENREGISTREE'
  typeLibelle: string
  dateCreation: string
  dateDerniereUtilisation: string | null
  /** La collecte, les listes, les modèles et les conseils sont ouverts pour cette page. */
  donneesDisponibles: boolean
  supprimable: boolean
  acces: AccesPage | null
}

export const PAGE_ID_VALIDE = /^\d{5,30}$/

export const nomDePage = (page: PageFacebook) => page.alias || page.nomOfficiel || page.fbPageId
