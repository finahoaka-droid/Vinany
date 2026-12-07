import axios from 'axios'
import type { EntrainementResultat } from '@/models/EntrainementModel'

const httpClient = axios.create({
  baseURL: import.meta.env.VITE_APP_API_URL || 'http://localhost:9000/vinany',
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 120000, // 2 minutes pour laisser le temps à la validation croisée 50-plis Weka
})

export const EntrainementService = {
  /**
   * Déclenche le pipeline complet d'évaluation, entraînement et stockage des modèles Weka.
   */
  async lancerEntrainement(): Promise<EntrainementResultat> {
    const response = await httpClient.post<EntrainementResultat>('/entrainement/lancer')
    return response.data
  },

  /**
   * Récupère le dernier résultat d'entraînement produit dans la session courante.
   */
  async getDernierResultat(): Promise<EntrainementResultat | null> {
    try {
      const response = await httpClient.get<EntrainementResultat>('/entrainement/dernier-resultat')
      return response.data
    } catch {
      return null
    }
  },
}

export default EntrainementService
