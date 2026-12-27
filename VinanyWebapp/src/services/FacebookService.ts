import { creerClientHttp } from '@/services/http'
import type { ChoixFacebook, ResultatPageFacebook } from '@/models/FacebookModel'

const httpClient = creerClientHttp()

export const FacebookService = {
  async disponible(): Promise<boolean> {
    return (await httpClient.get<{ disponible: boolean }>('/facebook/disponibilite')).data
      .disponible
  },

  /** Adresse de la fenêtre de consentement, valable une fois. */
  async demander(aReconnecter?: string): Promise<string> {
    return (await httpClient.post<{ url: string }>('/facebook/autorisation', { aReconnecter })).data
      .url
  },

  async choix(ref: string): Promise<ChoixFacebook> {
    return (await httpClient.get<ChoixFacebook>(`/facebook/choix/${ref}`)).data
  },

  async confirmer(ref: string, pages: string[]): Promise<ResultatPageFacebook[]> {
    return (
      await httpClient.post<ResultatPageFacebook[]>(`/facebook/choix/${ref}/confirmer`, { pages })
    ).data
  },

  async abandonner(ref: string): Promise<void> {
    await httpClient.delete(`/facebook/choix/${ref}`)
  },
}

export default FacebookService
