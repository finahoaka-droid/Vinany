const navigations = [
  // ENTITIES NAVIGATION
  {
    icon: 'fas fa-layer-group',
    sectionName: 'navbar.entities',
    navChilds: [
      {
        navTitle: 'entities.donneesFacebookBrute.nav.title',
        navChilds: [
          {
            navTitle: 'entities.donneesFacebookBrute.nav.list',
            navLink: '/donneesFacebookBrutes',
          },
          {
            navTitle: 'entities.donneesFacebookBrute.nav.create',
            navLink: '/donneesFacebookBrutes/create',
          },
        ],
      },

      {
        navTitle: 'entities.donneesFacebookEncoded.nav.title',
        navChilds: [
          {
            navTitle: 'entities.donneesFacebookEncoded.nav.list',
            navLink: '/donneesFacebookEncodeds',
          },
          {
            navTitle: 'entities.donneesFacebookEncoded.nav.create',
            navLink: '/donneesFacebookEncodeds/create',
          },
        ],
      },

      {
        navTitle: 'entities.modelesRegressionFacebook.nav.title',
        navChilds: [
          {
            navTitle: 'entities.modelesRegressionFacebook.nav.list',
            navLink: '/modelesRegressionFacebooks',
          },
          {
            navTitle: 'entities.modelesRegressionFacebook.nav.create',
            navLink: '/modelesRegressionFacebooks/create',
          },
        ],
      },
    ],
  },
  // VIEWS NAVIGATION
  {
    icon: 'fas fa-box',
    sectionName: 'navbar.views',
    navChilds: [],
  },
]
export default navigations
