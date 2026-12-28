import type { RouteRecordRaw } from 'vue-router'

const donneesFacebookEncodedRoutes: Array<RouteRecordRaw> = [
  {
    path: 'donneesFacebookEncodeds',
    name: 'donneesFacebookEncodedlistview',
    component: () => import('@/views/donneesFacebookEncoded/DonneesFacebookEncodedListView.vue'),
    meta: { pleinePage: true },
  },
  {
    path: 'donneesFacebookEncodeds/:id',
    name: 'donneesFacebookEncodeddetailsview',
    component: () => import('@/views/donneesFacebookEncoded/DonneesFacebookEncodedDetailsView.vue'),
  },
  {
    path: 'donneesFacebookEncodeds/update/:id',
    name: 'donneesFacebookEncodedupdateview',
    component: () => import('@/views/donneesFacebookEncoded/DonneesFacebookEncodedUpdateView.vue'),
  },
  {
    path: 'donneesFacebookEncodeds/create',
    name: 'donneesFacebookEncodedcreateview',
    component: () => import('@/views/donneesFacebookEncoded/DonneesFacebookEncodedCreateView.vue'),
  },
]

export default donneesFacebookEncodedRoutes
