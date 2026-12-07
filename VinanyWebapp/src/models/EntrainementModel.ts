/**
 * Résultat de l'évaluation et de l'entraînement pour une variable cible donnée.
 */
export interface CibleResultat {
  cible: string // ex: "reactions_classe", "commentaires_classe", "vues_classe"
  verdict: 'FIABLE' | 'NON_FIABLE' | 'INSUFFISANT' | 'ERREUR' | string
  modele: string // ex: "J48 contraint", "Random Forest", "aucun"
  accuracy: number | null // Pourcentage 0–100
  baseline: number | null // Pourcentage 0–100 (classe majoritaire)
  nbInstances: number | null // Nombre de publications analysées
  resume: string // Rapport textuel détaillé Weka
  stocke: boolean // Vrai si enregistré dans la base PostgreSQL
  nomModeleDb: string | null // Identifiant inséré en table PostgreSQL
  /** Ce que contient chaque classe pour ce modèle, ex. { faible: "0 à 16 réactions", ... } */
  descriptionsClasses?: Record<string, string> | null
}

/**
 * Rapport complet retourné par le pipeline d'entraînement Weka.
 */
export interface EntrainementResultat {
  message: string
  erreur: string | null
  cibles: CibleResultat[]
}
