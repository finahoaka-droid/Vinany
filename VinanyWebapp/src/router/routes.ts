import type { RouteRecordRaw } from 'vue-router'
import HomeView from '@/views/HomeView.vue'
import SettingsView from '@/views/settings/SettingsView.vue'
import NotFoundView from '@/views/error/NotFoundView.vue'
import MainLayout from '@/layouts/MainLayout.vue'
import PublicLayout from '@/layouts/PublicLayout.vue'
import AccueilView from '@/views/public/AccueilView.vue'
import donneesFacebookBruteRoutes from './entities/donneesFacebookBruteRoutes'
import donneesFacebookEncodedRoutes from './entities/donneesFacebookEncodedRoutes'
import modelesClassificationFacebookRoutes from './entities/modelesClassificationFacebookRoutes'

/** Écrans qui lisent les publications ou les modèles de la page active. */
const avecDonnees = (liste: RouteRecordRaw[]): RouteRecordRaw[] =>
  liste.map((route) => ({ ...route, meta: { ...route.meta, donnees: true } }))

/**
 * Sans meta, une route demande une session. publique : ouverte à tous.
 * visiteur : un compte connecté est renvoyé vers son espace.
 */
const routes: Array<RouteRecordRaw> = [
  {
    path: '/',
    component: PublicLayout,
    children: [
      {
        path: '',
        name: 'accueil',
        component: AccueilView,
        meta: { publique: true, visiteur: true },
      },
      {
        path: 'connexion',
        name: 'connexion',
        component: () => import('@/views/public/ConnexionView.vue'),
        meta: { publique: true, visiteur: true },
      },
      {
        path: 'inscription',
        name: 'inscription',
        component: () => import('@/views/public/InscriptionView.vue'),
        meta: { publique: true, visiteur: true },
      },
      {
        path: 'donnees-personnelles',
        name: 'donnees-personnelles',
        component: () => import('@/views/public/DonneesPersonnellesView.vue'),
        meta: { publique: true },
      },
      {
        path: 'mot-de-passe',
        name: 'mot-de-passe',
        component: () => import('@/views/public/MotDePasseProvisoireView.vue'),
      },
    ],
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
      ...avecDonnees([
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
        ...donneesFacebookBruteRoutes,
        ...donneesFacebookEncodedRoutes,
        ...modelesClassificationFacebookRoutes,
      ]),
      { path: 'pages', name: 'pages', component: () => import('@/views/pages/PagesView.vue') },
      {
        path: 'pages/facebook/:ref',
        name: 'choix-facebook',
        component: () => import('@/views/pages/ChoixFacebookView.vue'),
      },
      { path: 'pages/:id', name: 'page', component: () => import('@/views/pages/PageView.vue') },
      { path: 'settings', name: 'settings', component: SettingsView },
      {
        path: 'compte',
        name: 'compte',
        component: () => import('@/views/compte/CompteView.vue'),
      },
      {
        path: 'design-system',
        name: 'design-system',
        component: () => import('@/views/designSystem/DesignSystemView.vue'),
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: NotFoundView,
    meta: { publique: true },
  },
]
export default routes
