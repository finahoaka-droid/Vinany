import type { RouteRecordRaw } from 'vue-router'

const modelesClassificationFacebookRoutes: Array<RouteRecordRaw> = [
  {
    path: 'modelesClassificationFacebooks',
    name: 'modelesClassificationFacebooklistview',
    component: () =>
      import('@/views/modelesClassificationFacebook/ModelesClassificationFacebookListView.vue'),
    meta: { pleinePage: true },
  },
  {
    path: 'modelesClassificationFacebooks/:id',
    name: 'modelesClassificationFacebookdetailsview',
    component: () =>
      import('@/views/modelesClassificationFacebook/ModelesClassificationFacebookDetailsView.vue'),
  },
  {
    path: 'modelesClassificationFacebooks/update/:id',
    name: 'modelesClassificationFacebookupdateview',
    component: () =>
      import('@/views/modelesClassificationFacebook/ModelesClassificationFacebookUpdateView.vue'),
  },
  {
    path: 'modelesClassificationFacebooks/create',
    name: 'modelesClassificationFacebookcreateview',
    component: () =>
      import('@/views/modelesClassificationFacebook/ModelesClassificationFacebookCreateView.vue'),
  },
]

export default modelesClassificationFacebookRoutes
