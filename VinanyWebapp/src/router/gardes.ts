import type { RouteLocationNormalized, RouteLocationRaw } from 'vue-router'
import type { Compte } from '@/models/CompteModel'

/**
 * Décide de l'écran à ouvrir. Renvoie true si la route demandée est permise.
 * donneesOuvertes : la page active a accès à la collecte et aux analyses.
 */
export function verifierAcces(
  to: Pick<RouteLocationNormalized, 'name' | 'path' | 'fullPath' | 'meta'>,
  compte: Compte | null,
  donneesOuvertes: boolean,
): true | RouteLocationRaw {
  if (!compte) {
    return to.meta.publique ? true : { name: 'connexion', query: { suite: to.fullPath } }
  }
  if (compte.motDePasseAChanger) {
    return to.name === 'mot-de-passe' || to.name === 'donnees-personnelles'
      ? true
      : { name: 'mot-de-passe' }
  }
  if (to.meta.visiteur || to.name === 'mot-de-passe') return { name: 'home' }
  if (to.meta.donnees && !donneesOuvertes) return { name: 'home' }
  return true
}
