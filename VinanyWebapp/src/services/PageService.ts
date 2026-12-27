import { creerClientHttp } from '@/services/http'
import type { PageFacebook } from '@/models/PageModel'

const httpClient = creerClientHttp()

export const PageService = {
  async lister(): Promise<PageFacebook[]> {
    return (await httpClient.get<PageFacebook[]>('/pages')).data
  },

  async ajouter(pageId: string, accessToken: string): Promise<PageFacebook> {
    return (await httpClient.post<PageFacebook>('/pages', { pageId, accessToken })).data
  },

  async renommer(id: string, alias: string): Promise<PageFacebook> {
    return (await httpClient.patch<PageFacebook>(`/pages/${id}`, { alias })).data
  },

  async supprimer(id: string): Promise<void> {
    await httpClient.delete(`/pages/${id}`)
  },

  /** Retient la page pour la prochaine connexion. */
  async activer(id: string): Promise<void> {
    await httpClient.put(`/pages/${id}/active`)
  },

  async enregistrerJeton(id: string, accessToken: string): Promise<PageFacebook> {
    return (await httpClient.put<PageFacebook>(`/pages/${id}/acces`, { accessToken })).data
  },

  async oublierJeton(id: string): Promise<PageFacebook> {
    return (await httpClient.delete<PageFacebook>(`/pages/${id}/acces`)).data
  },

  async verifier(id: string): Promise<PageFacebook> {
    return (await httpClient.post<PageFacebook>(`/pages/${id}/verifier`)).data
  },
}

export default PageService
