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
        navTitle: 'entities.modelesClassificationFacebook.nav.title',
        navChilds: [
          {
            navTitle: 'entities.modelesClassificationFacebook.nav.list',
            navLink: '/modelesClassificationFacebooks',
          },
          {
            navTitle: 'entities.modelesClassificationFacebook.nav.create',
            navLink: '/modelesClassificationFacebooks/create',
          },
        ],
      },
    ],
  },
  // VIEWS NAVIGATION
  {
    icon: 'fas fa-layer-group',
    sectionName: 'navbar.views',
    navChilds: [
      {
        navTitle: 'navbar.collecte',
        navLink: '/collecte',
      },
      {
        navTitle: 'navbar.entrainement',
        navLink: '/entrainement',
      },
      {
        navTitle: 'navbar.simulation',
        navLink: '/simulation',
      },
      {
        navTitle: 'navbar.recommandation',
        navLink: '/recommandation',
      },
      {
        navTitle: 'navbar.suivi',
        navLink: '/suivi',
      },
    ],
  },
]
export default navigations
