import axios from 'axios'
import type { SuiviResultat } from '@/models/SuiviModel'

const httpClient = axios.create({
  baseURL: import.meta.env.VITE_APP_API_URL || 'http://localhost:9000/vinany',
  headers: { 'Content-Type': 'application/json' },
})

export const SuiviService = {
  async lire(): Promise<SuiviResultat> {
    const res = await httpClient.get<SuiviResultat>('/suivi/publications')
    return res.data
  },

  /** Démarre un relevé en tâche de fond : relire le suivi jusqu'à `enCours` faux. */
  async relever(): Promise<SuiviResultat> {
    const res = await httpClient.post<SuiviResultat>('/suivi/releve')
    return res.data
  },
}
