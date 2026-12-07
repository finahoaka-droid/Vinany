import axios from 'axios'
import type { SimulationRequest, SimulationResultat } from '@/models/SimulationModel'

const httpClient = axios.create({
  baseURL: import.meta.env.VITE_APP_API_URL || 'http://localhost:9000/vinany',
  headers: {
    'Content-Type': 'application/json',
  },
})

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
