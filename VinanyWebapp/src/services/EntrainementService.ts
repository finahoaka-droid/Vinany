import { creerClientHttp } from '@/services/http'
import type { EntrainementProgression } from '@/models/EntrainementModel'

const httpClient = creerClientHttp()

export const EntrainementService = {
  /** Lance l'entraînement en tâche de fond. La progression se lit ensuite. */
  async lancer(): Promise<EntrainementProgression> {
    const response = await httpClient.post<EntrainementProgression>('/entrainement/lancer-async')
    return response.data
  },

  async getProgression(): Promise<EntrainementProgression> {
    const response = await httpClient.get<EntrainementProgression>('/entrainement/progression')
    return response.data
  },

  /** Entraînements finis, du plus récent au plus ancien. */
  async getHistorique(): Promise<EntrainementProgression[]> {
    const response = await httpClient.get<EntrainementProgression[]>('/entrainement/historique')
    return response.data
  },
}

export default EntrainementService
