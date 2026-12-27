export type CibleModele = 'reactions_classe' | 'commentaires_classe' | 'vues_classe'

export const CIBLES_MODELE: CibleModele[] = [
  'reactions_classe',
  'commentaires_classe',
  'vues_classe',
]

/** Une version d'un modèle de la page, sans son contenu. */
export interface VersionModele {
  id: number
  entrainementId: string | null
  cible: string
  nom: string | null
  date: string | null
  algorithme: string | null
  algorithmeCode: string | null
  verdict: string | null
  nbPublications: number | null
  versionEncodeur: string | null
  compatibilite: string
  /** Faux pour un ancien format : la version reste visible, sans pouvoir prédire. */
  utilisable: boolean
}
