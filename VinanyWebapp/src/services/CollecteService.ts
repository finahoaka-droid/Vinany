import axios from 'axios'
import type {
  CollecteRequest,
  CollecteResultat,
  CollecteProgression,
  FacebookConnexionInfo,
  ConfigurationFacebookInfo,
  ConfigurationFacebookRequest,
} from '@/models/CollecteModel'

const httpClient = axios.create({
  baseURL: import.meta.env.VITE_APP_API_URL || 'http://localhost:9000/vinany',
  headers: {
    'Content-Type': 'application/json',
  },
})

export const CollecteService = {
  /**
   * Vérifie que le token d'accès Facebook configuré dans le backend est valide.
   */
  async testConnexion(): Promise<FacebookConnexionInfo> {
    const response = await httpClient.get<FacebookConnexionInfo>('/collecte/test-connexion')
    return response.data
  },

  /**
   * Lit la page Facebook configurée (le token n'est renvoyé que masqué).
   */
  async getConfiguration(): Promise<ConfigurationFacebookInfo> {
    const response = await httpClient.get<ConfigurationFacebookInfo>('/configuration/facebook')
    return response.data
  },

  /**
   * Enregistre l'identifiant et le token de la Page. Le backend vérifie
   * le token auprès de Meta avant de l'enregistrer.
   */
  async enregistrerConfiguration(
    payload: ConfigurationFacebookRequest,
  ): Promise<ConfigurationFacebookInfo> {
    const response = await httpClient.put<ConfigurationFacebookInfo>(
      '/configuration/facebook',
      payload,
    )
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
