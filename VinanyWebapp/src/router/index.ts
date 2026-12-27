import { createRouter, createWebHistory } from 'vue-router'
import routes from './routes'
import { verifierAcces } from './gardes'
import { useFreezeScreenStore } from '@/stores/useFreezeScreenStore'
import { useSessionStore } from '@/stores/useSessionStore'
import { usePagesStore } from '@/stores/usePagesStore'
import { codeErreur, surFinDeSession } from '@/services/http'
import { rechargerVers } from '@/utils/navigation'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
})

router.beforeEach(async (to) => {
  const loading = useFreezeScreenStore()
  loading.freeze('Loading')
  const session = useSessionStore()
  await session.charger()
  const pages = usePagesStore()
  if (session.compte && !session.compte.motDePasseAChanger) {
    try {
      await pages.charger(session.compte.id)
    } catch (erreur) {
      // Sans code, l'API est arrêtée : la prochaine navigation réessaie.
      if (!(await codeErreur(erreur))) session.serveurInjoignable = true
    }
  }
  return verifierAcces(to, session.compte, pages.donneesOuvertes)
})

router.afterEach(() => {
  const loading = useFreezeScreenStore()
  setTimeout(() => loading.unfreeze(), 150) // small delay to prevent flicker
})

router.onError(() => useFreezeScreenStore().unfreeze())

/** Session expirée ou fermée ailleurs pendant l'utilisation : tout l'état local est abandonné. */
surFinDeSession((raison) => {
  if (!useSessionStore().estConnecte) return
  if (raison === 'MOT_DE_PASSE_A_CHANGER') {
    rechargerVers('/mot-de-passe')
    return
  }
  if (raison === 'PAGE_INTROUVABLE') {
    usePagesStore().oublierChoix()
    rechargerVers('/home')
    return
  }
  const suite = encodeURIComponent(router.currentRoute.value.fullPath)
  rechargerVers(`/connexion?expiree=1&suite=${suite}`)
})

export default router
