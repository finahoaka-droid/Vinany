import { creerClientHttp } from '@/services/http'
import type { VersionModele } from '@/models/VersionModele'

const httpClient = creerClientHttp()

export const VersionModeleService = {
  /** Versions de la page active, la plus récente en premier. */
  async lister(): Promise<VersionModele[]> {
    const response = await httpClient.get<VersionModele[]>(
      '/modelesclassificationfacebooks/versions',
    )
    return response.data
  },
}
