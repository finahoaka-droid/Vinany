import { createRouter, createWebHistory } from 'vue-router'
import routes from './routes'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  // Navigation fluide : on revient en haut de la nouvelle page, sans écran de chargement
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) return { el: to.hash, behavior: 'smooth' }
    return { top: 0 }
  },
})

/*
 * Plus d'écran « Loading » entre deux pages : le changement est immédiat.
 * Les pages chargées à la demande sont téléchargées en avance, dès que le
 * navigateur est libre, pour qu'aucun clic n'attende le réseau.
 */
router.isReady().then(() => {
  const precharger = () => {
    for (const r of router.getRoutes()) {
      const c = r.components?.default
      if (typeof c === 'function') {
        ;(c as () => Promise<unknown>)().catch(() => {})
      }
    }
  }
  const w = window as Window & { requestIdleCallback?: (cb: () => void) => void }
  if (w.requestIdleCallback) w.requestIdleCallback(precharger)
  else setTimeout(precharger, 1500)
})

export default router
