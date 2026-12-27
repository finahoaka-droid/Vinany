import { creerClientHttp } from '@/services/http'
import type {
  CollecteLancee,
  CollecteRapideRequest,
  CollecteRequest,
  CollecteResultat,
  CollecteProgression,
  FacebookConnexionInfo,
} from '@/models/CollecteModel'

const httpClient = creerClientHttp()

export const CollecteService = {
  /**
   * Vérifie que le jeton de la page active est valide.
   */
  async testConnexion(): Promise<FacebookConnexionInfo> {
    const response = await httpClient.get<FacebookConnexionInfo>('/collecte/test-connexion')
    return response.data
  },

  /**
   * Lance la collecte de façon asynchrone (tâche de fond).
   * Recommandé pour éviter tout timeout HTTP.
   */
  async lancerCollecteAsync(payload: CollecteRequest): Promise<CollecteProgression> {
    const response = await httpClient.post<CollecteProgression>('/collecte/lancer-async', payload)
    return response.data
  },

  /**
   * Lance une collecte avec un jeton saisi, sans page enregistrée.
   */
  async lancerCollecteRapide(payload: CollecteRapideRequest): Promise<CollecteLancee> {
    const response = await httpClient.post<CollecteLancee>('/collecte/rapide', payload)
    return response.data
  },

  /**
   * Lance la collecte de façon synchrone.
   */
  async lancerCollecte(payload: CollecteRequest): Promise<CollecteResultat> {
    const response = await httpClient.post<CollecteResultat>('/collecte/lancer', payload)
    return response.data
  },

  /**
   * Interroge l'état d'avancement de la collecte en temps réel.
   * Retourne notamment actuel / total (ex: 24/100).
   */
  async getProgression(): Promise<CollecteProgression> {
    const response = await httpClient.get<CollecteProgression>('/collecte/progression')
    return response.data
  },

  /**
   * Réinitialise l'état de la progression.
   */
  async reinitialiser(): Promise<CollecteProgression> {
    const response = await httpClient.post<CollecteProgression>('/collecte/reinitialiser')
    return response.data
  },
}

export default CollecteService
