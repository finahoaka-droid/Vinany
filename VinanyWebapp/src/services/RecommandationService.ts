import axios from 'axios'
import type { RecommandationRequest, RecommandationResultat } from '@/models/RecommandationModel'

const httpClient = axios.create({
  baseURL: import.meta.env.VITE_APP_API_URL || 'http://localhost:9000/vinany',
  headers: { 'Content-Type': 'application/json' },
})

export const RecommandationService = {
  /** Récupère les classes disponibles par variable cible depuis les derniers modèles entraînés. */
  async getClasses(): Promise<Record<string, string[]>> {
    const res = await httpClient.get<Record<string, string[]>>('/recommandation/classes')
    return res.data
  },

  /** Ce que contient chaque classe (ex. faible = « 0 à 16 réactions »), par cible, pour les derniers modèles. */
  async getDescriptionsClasses(): Promise<Record<string, Record<string, string>>> {
    const res = await httpClient.get<Record<string, Record<string, string>>>(
      '/recommandation/classes/descriptions',
    )
    return res.data
  },

  /** Mode RECOMMANDER : profils observés qui maximisent les classes cibles voulues. */
  async recommander(payload: RecommandationRequest): Promise<RecommandationResultat> {
    const res = await httpClient.post<RecommandationResultat>(
      '/recommandation/recommander',
      payload,
    )
    return res.data
  },

  /** Mode SUGGERER : modifications concrètes pour améliorer un brouillon de publication. */
  async suggerer(payload: RecommandationRequest): Promise<RecommandationResultat> {
    const res = await httpClient.post<RecommandationResultat>('/recommandation/suggerer', payload)
    return res.data
  },
}

export default RecommandationService
