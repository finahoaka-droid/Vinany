import { creerClientHttp } from '@/services/http'
import type { SimulationRequest, SimulationResultat } from '@/models/SimulationModel'

const httpClient = creerClientHttp()

export const SimulationService = {
  /**
   * Envoie les caractéristiques d'une publication simulée et retourne la prédiction
   * calculée par les modèles Weka de classification.
   */
  async predire(payload: SimulationRequest): Promise<SimulationResultat> {
    const response = await httpClient.post<SimulationResultat>('/simulation/predire', payload)
    return response.data
  },
}

export default SimulationService
