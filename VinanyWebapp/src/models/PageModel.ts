export interface PermissionPage {
  code: string
  libelle: string
  accordee: boolean
}

export interface AccesPage {
  etatCode: 'VALIDE' | 'PARTIEL' | 'EXPIRE' | 'REVOQUE' | 'DROIT_MANQUANT' | string
  etatLibelle: string
  /** Dernière réponse de Meta sur ce jeton. */
  dateControle: string | null
  dateExpiration: string | null
  /** Fin de l'accès aux données, fixée par Meta même si le jeton n'expire pas. */
  dateFinDonnees: string | null
  dateEmission: string | null
  /** Application Meta émettrice. Absente : droits et échéances inconnus. */
  application: string | null
  permissions: PermissionPage[]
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
  nbPublications: number
  nbModeles: number
  acces: AccesPage | null
}

export const PAGE_ID_VALIDE = /^\d{5,30}$/

const JOURS_DE_RAPPEL = 14

/** Première date à laquelle le jeton cessera de servir, si Meta l'a annoncée. */
export function echeanceDe(acces: AccesPage): string | null {
  const dates = [acces.dateExpiration, acces.dateFinDonnees].filter((d): d is string => !!d)
  return dates.sort((a, b) => Date.parse(a) - Date.parse(b))[0] ?? null
}

export function echeanceProche(acces: AccesPage): boolean {
  const date = echeanceDe(acces)
  return !!date && Date.parse(date) - Date.now() < JOURS_DE_RAPPEL * 86_400_000
}

export const nomDePage = (page: PageFacebook) => page.alias || page.nomOfficiel || page.fbPageId
