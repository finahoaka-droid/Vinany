/**
 * Classes « faible / moyen / élevé » des réactions, des commentaires et des vues.
 *
 * Ces noms situent une publication par rapport au niveau récent de la page ; ils ne jugent pas sa
 * qualité. La tranche exacte de chaque classe évolue avec la page et est fournie par le serveur. Le backend envoie les noms sans accent (`faible`, `moyen`, `eleve`) ;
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
