/**
 * Recharge entièrement l'application. Les listes, brouillons et résultats gardés en mémoire
 * par les composables disparaissent avec la page, ce qu'une navigation interne ne garantit pas.
 */
export function rechargerVers(chemin: string) {
  window.location.assign(chemin)
}

/** N'accepte qu'un chemin interne, pour qu'un lien reçu ne mène pas vers un autre site. */
export function cheminInterne(valeur: unknown, defaut = '/home'): string {
  return typeof valeur === 'string' && /^\/(?![/\\])/.test(valeur) ? valeur : defaut
}
