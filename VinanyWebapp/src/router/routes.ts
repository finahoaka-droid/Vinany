import type { RouteRecordRaw } from 'vue-router'
import HomeView from '@/views/HomeView.vue'
import SettingsView from '@/views/settings/SettingsView.vue'
import NotFoundView from '@/views/error/NotFoundView.vue'
import MainLayout from '@/layouts/MainLayout.vue'
import donneesFacebookBruteRoutes from './entities/donneesFacebookBruteRoutes'
import donneesFacebookEncodedRoutes from './entities/donneesFacebookEncodedRoutes'
import modelesClassificationFacebookRoutes from './entities/modelesClassificationFacebookRoutes'

const routes: Array<RouteRecordRaw> = [
  {
    path: '/',
    redirect: '/home',
  },
  {
    path: '/',
    component: MainLayout,
    children: [
      { path: 'home', name: 'home', component: HomeView },
      {
        path: 'collecte',
        name: 'collecte',
        component: () => import('@/views/collecte/CollecteView.vue'),
      },
      {
        path: 'entrainement',
        name: 'entrainement',
        component: () => import('@/views/entrainement/EntrainementView.vue'),
      },
      {
        path: 'simulation',
        name: 'simulation',
        component: () => import('@/views/simulation/SimulationView.vue'),
      },
      {
        path: 'recommandation',
        name: 'recommandation',
        component: () => import('@/views/recommandation/RecommandationView.vue'),
      },
      {
        path: 'suivi',
        name: 'suivi',
        component: () => import('@/views/suivi/SuiviView.vue'),
      },
      { path: 'settings', name: 'settings', component: SettingsView },
      {
        path: 'design-system',
        name: 'design-system',
        component: () => import('@/views/designSystem/DesignSystemView.vue'),
      },
      ...donneesFacebookBruteRoutes,
      ...donneesFacebookEncodedRoutes,
      ...modelesClassificationFacebookRoutes,
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: NotFoundView,
  },
]
export default routes
