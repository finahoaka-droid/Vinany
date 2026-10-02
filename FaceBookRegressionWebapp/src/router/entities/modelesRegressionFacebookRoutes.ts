import type { RouteRecordRaw } from 'vue-router'

const modelesRegressionFacebookRoutes: Array<RouteRecordRaw> = [
  {
    path: 'modelesRegressionFacebooks',
    name: 'modelesRegressionFacebooklistview',
    component: () =>
      import('@/views/modelesRegressionFacebook/ModelesRegressionFacebookListView.vue'),
  },
  {
    path: 'modelesRegressionFacebooks/:id',
    name: 'modelesRegressionFacebookdetailsview',
    component: () =>
      import('@/views/modelesRegressionFacebook/ModelesRegressionFacebookDetailsView.vue'),
  },
  {
    path: 'modelesRegressionFacebooks/update/:id',
    name: 'modelesRegressionFacebookupdateview',
    component: () =>
      import('@/views/modelesRegressionFacebook/ModelesRegressionFacebookUpdateView.vue'),
  },
  {
    path: 'modelesRegressionFacebooks/create',
    name: 'modelesRegressionFacebookcreateview',
    component: () =>
      import('@/views/modelesRegressionFacebook/ModelesRegressionFacebookCreateView.vue'),
  },
]

export default modelesRegressionFacebookRoutes
