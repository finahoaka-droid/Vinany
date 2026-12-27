import axios, { type AxiosInstance, type AxiosRequestConfig } from 'axios'
import type { JetonCsrf } from '@/models/CompteModel'

/** L'interface et l'API partagent une seule origine, grâce au proxy de Vite. */
export const URL_API: string = import.meta.env.VITE_APP_API_URL || '/vinany'

const METHODES_SANS_CSRF = ['get', 'head', 'options']

const EN_TETE_PAGE = 'X-Vinany-Rattachement'
/** Ces routes désignent la page dans leur chemin ou n'en ont pas besoin. */
const SANS_PAGE_ACTIVE = /^\/?(auth|pages|facebook)(\/|$)/

type RequeteRejouable = AxiosRequestConfig & { dejaRejouee?: boolean }
export type RaisonFin = 'SESSION_REQUISE' | 'MOT_DE_PASSE_A_CHANGER' | 'PAGE_INTROUVABLE'

let jeton: Promise<JetonCsrf> | null = null
let pageActive: string | null = null
let signalerFin: (raison: RaisonFin) => void = () => {}

/** Page transmise avec chaque appel métier. L'API vérifie qu'elle appartient au compte. */
export function definirPageActive(id: string | null) {
  pageActive = id
}

/** Appelé quand l'API refuse la session ou la page en cours. Le routeur s'y abonne au démarrage. */
export function surFinDeSession(action: (raison: RaisonFin) => void) {
  signalerFin = action
}

/** Le jeton CSRF change avec la session : à oublier après une connexion ou une déconnexion. */
export function oublierJetonCsrf() {
  jeton = null
}

function lireJetonCsrf(): Promise<JetonCsrf> {
  jeton ??= axios
    .get<JetonCsrf>(URL_API + '/auth/csrf')
    .then((r) => r.data)
    .catch((erreur) => {
      jeton = null
      throw erreur
    })
  return jeton
}

/** Lit le code d'erreur de l'API, y compris quand la réponse attendue était un fichier. */
export async function codeErreur(erreur: unknown): Promise<string | undefined> {
  if (!axios.isAxiosError(erreur)) return undefined
  let corps: unknown = erreur.response?.data
  if (corps instanceof Blob) {
    try {
      corps = JSON.parse(await corps.text())
    } catch {
      return undefined
    }
  }
  return (corps as { errors?: { code?: string } } | undefined)?.errors?.code
}

/** Message de l'API s'il existe, sinon le texte fourni. */
export function messageErreur(erreur: unknown, defaut: string): string {
  if (axios.isAxiosError(erreur)) {
    return (erreur.response?.data as { message?: string } | undefined)?.message || defaut
  }
  return defaut
}

export function creerClientHttp(config?: AxiosRequestConfig): AxiosInstance {
  const client = axios.create({
    baseURL: URL_API,
    headers: { 'Content-Type': 'application/json' },
    ...config,
  })

  client.interceptors.request.use(async (requete) => {
    if (pageActive && !SANS_PAGE_ACTIVE.test(requete.url ?? '')) {
      requete.headers.set(EN_TETE_PAGE, pageActive)
    }
    if (!METHODES_SANS_CSRF.includes((requete.method ?? 'get').toLowerCase())) {
      const { enTete, jeton: valeur } = await lireJetonCsrf()
      requete.headers.set(enTete, valeur)
    }
    return requete
  })

  client.interceptors.response.use(undefined, async (erreur: unknown) => {
    const code = await codeErreur(erreur)
    if (code === 'CSRF_INVALIDE' && axios.isAxiosError(erreur) && erreur.config) {
      // Le filtre CSRF passe avant les contrôleurs : la demande n'a rien modifié, elle peut être rejouée.
      const requete = erreur.config as RequeteRejouable
      oublierJetonCsrf()
      if (!requete.dejaRejouee) {
        return client.request({ ...requete, dejaRejouee: true } as RequeteRejouable)
      }
    }
    if (code === 'SESSION_REQUISE' || code === 'MOT_DE_PASSE_A_CHANGER') signalerFin(code)
    if (code === 'PAGE_INTROUVABLE' && axios.isAxiosError(erreur)) {
      // La page active a été supprimée ailleurs. Sur une fiche, l'écran affiche lui-même le refus.
      if (erreur.config?.headers?.[EN_TETE_PAGE]) signalerFin(code)
    }
    throw erreur
  })

  return client
}
