import 'vue-router'

declare module 'vue-router' {
  interface RouteMeta {
    /** La page pose elle-même son en-tête navy et sa feuille de contenu */
    pleinePage?: boolean
  }
}
