import type { RouteRecordRaw } from 'vue-router'
import HomeView from '@/views/HomeView.vue'
import SettingsView from '@/views/settings/SettingsView.vue'
import NotFoundView from '@/views/error/NotFoundView.vue'
import MainLayout from '@/layouts/MainLayout.vue'
import donneesFacebookBruteRoutes from './entities/donneesFacebookBruteRoutes'
import donneesFacebookEncodedRoutes from './entities/donneesFacebookEncodedRoutes'
import modelesRegressionFacebookRoutes from './entities/modelesRegressionFacebookRoutes'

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
      { path: 'settings', name: 'settings', component: SettingsView },
      ...donneesFacebookBruteRoutes,
      ...donneesFacebookEncodedRoutes,
      ...modelesRegressionFacebookRoutes,
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: NotFoundView,
  },
]
export default routes
