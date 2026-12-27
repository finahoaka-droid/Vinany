import type { RouteLocationNormalized, RouteLocationRaw } from 'vue-router'
import type { Compte } from '@/models/CompteModel'

/**
 * Décide de l'écran à ouvrir. Renvoie true si la route demandée est permise.
 * pageActive : le compte a au moins une page, dont les données peuvent être affichées.
 */
export function verifierAcces(
  to: Pick<RouteLocationNormalized, 'name' | 'path' | 'fullPath' | 'meta'>,
  compte: Compte | null,
  pageActive: boolean,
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
  if (to.meta.donnees && !pageActive) return { name: 'home' }
  return true
}
