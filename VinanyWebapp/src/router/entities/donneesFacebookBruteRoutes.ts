import type { RouteRecordRaw } from 'vue-router'

const donneesFacebookBruteRoutes: Array<RouteRecordRaw> = [
  {
    path: 'donneesFacebookBrutes',
    name: 'donneesFacebookBrutelistview',
    component: () => import('@/views/donneesFacebookBrute/DonneesFacebookBruteListView.vue'),
    meta: { pleinePage: true },
  },
  {
    path: 'donneesFacebookBrutes/:id',
    name: 'donneesFacebookBrutedetailsview',
    component: () => import('@/views/donneesFacebookBrute/DonneesFacebookBruteDetailsView.vue'),
  },
  {
    path: 'donneesFacebookBrutes/update/:id',
    name: 'donneesFacebookBruteupdateview',
    component: () => import('@/views/donneesFacebookBrute/DonneesFacebookBruteUpdateView.vue'),
  },
  {
    path: 'donneesFacebookBrutes/create',
    name: 'donneesFacebookBrutecreateview',
    component: () => import('@/views/donneesFacebookBrute/DonneesFacebookBruteCreateView.vue'),
  },
]

export default donneesFacebookBruteRoutes
