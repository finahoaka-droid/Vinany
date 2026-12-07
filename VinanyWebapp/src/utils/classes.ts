/**
 * Classes « faible / moyen / élevé » des réactions, des commentaires et des vues.
 *
 * Ce sont de simples noms de tranches de valeurs (par exemple faible = 0 à 16 réactions) ; ils ne
 * jugent pas la qualité d'un post. La tranche exacte de chaque classe dépend du modèle et est fournie
 * par le serveur. Le backend envoie les noms sans accent (`faible`, `moyen`, `eleve`) ;
 * l'accent est ajouté ici, à l'affichage.
 */
export const LIBELLES_CLASSE: Record<string, string> = {
  faible: 'Faible',
  moyen: 'Moyen',
  eleve: 'Élevé',
}

/** Ordre d'affichage des classes. */
export const ORDRE_CLASSES = ['faible', 'moyen', 'eleve']

/** Libellé affichable d'une classe ; les autres valeurs (ex. « 0 », « 1+ ») sont rendues telles quelles. */
export function libelleClasse(classe: string): string {
  return LIBELLES_CLASSE[classe] ?? classe
}

/** Trie faible, moyen, élevé quand ce sont bien ces classes ; sinon garde l'ordre reçu. */
export function ordonnerClasses(classes: string[]): string[] {
  if (!classes.every((c) => ORDRE_CLASSES.includes(c))) return classes
  return ORDRE_CLASSES.filter((c) => classes.includes(c))
}
