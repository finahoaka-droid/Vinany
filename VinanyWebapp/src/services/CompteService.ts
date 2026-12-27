import { creerClientHttp, oublierJetonCsrf } from '@/services/http'
import type { Compte } from '@/models/CompteModel'

const httpClient = creerClientHttp()

/** Exécute une action qui remplace la session, puis oublie le jeton CSRF de l'ancienne. */
async function changerDeSession<T>(action: () => Promise<T>): Promise<T> {
  try {
    return await action()
  } finally {
    oublierJetonCsrf()
  }
}

export const CompteService = {
  async moi(): Promise<Compte> {
    return (await httpClient.get<Compte>('/auth/moi')).data
  },

  inscrire(identifiant: string, motDePasse: string): Promise<Compte> {
    return changerDeSession(
      async () =>
        (await httpClient.post<Compte>('/auth/inscription', { identifiant, motDePasse })).data,
    )
  },

  connecter(identifiant: string, motDePasse: string): Promise<Compte> {
    return changerDeSession(
      async () =>
        (await httpClient.post<Compte>('/auth/connexion', { identifiant, motDePasse })).data,
    )
  },

  deconnecter(): Promise<void> {
    return changerDeSession(async () => {
      await httpClient.post('/auth/deconnexion')
    })
  },

  changerMotDePasse(ancienMotDePasse: string, nouveauMotDePasse: string): Promise<Compte> {
    return changerDeSession(
      async () =>
        (
          await httpClient.post<Compte>('/auth/mot-de-passe', {
            ancienMotDePasse,
            nouveauMotDePasse,
          })
        ).data,
    )
  },

  supprimer(motDePasse: string): Promise<void> {
    return changerDeSession(async () => {
      await httpClient.delete('/auth/moi', { data: { motDePasse } })
    })
  },
}

export default CompteService
