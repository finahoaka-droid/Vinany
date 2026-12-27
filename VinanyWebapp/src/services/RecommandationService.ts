import { creerClientHttp } from '@/services/http'
import type {
  ObjectifCible,
  RecommandationRequest,
  RecommandationResultat,
} from '@/models/RecommandationModel'

const httpClient = creerClientHttp()

export const RecommandationService = {
  /** Classes de chaque cible, avec leur tranche et le modèle dont elles viennent. */
  async getObjectifs(): Promise<Record<string, ObjectifCible>> {
    const res = await httpClient.get<Record<string, ObjectifCible>>('/recommandation/objectifs')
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
