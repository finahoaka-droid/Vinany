import type { PermissionPage } from '@/models/PageModel'

/** Page accordée dans Facebook, à confirmer dans Vinany. Son jeton reste sur le serveur. */
export interface PageProposee {
  fbPageId: string
  nom: string
  /** Absent si la page est nouvelle dans ce compte. */
  typeCode: 'NON_ENREGISTREE' | 'ENREGISTREE' | null
  /** Faux si le rôle de la personne ne donne pas accès aux statistiques. */
  analyse: boolean
}

export interface ChoixFacebook {
  /** Page à reconnecter, absente pour un ajout. */
  aReconnecter: string | null
  pages: PageProposee[]
  permissions: PermissionPage[]
}

export interface ResultatPageFacebook {
  fbPageId: string
  nom: string
  pageId: string | null
  code: string | null
  message: string | null
}
