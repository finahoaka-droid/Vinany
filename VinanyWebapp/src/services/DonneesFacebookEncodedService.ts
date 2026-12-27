import api from '@/services/api'
import { creerClientHttp } from '@/services/http'
import { getFilenameFromHeaders, triggerFileDownload } from '@/utils/download.ts'
import RestResponse from '@/models/api/RestResponseModel'
import { type IPageResponse } from '@/models/api/PageResponseModel'
import {
  PaginationRequestParameter,
  RequestModel,
  SortFieldParameter,
} from '@/models/api/RequestModel'
import { DonneesFacebookEncoded } from '@/models/DonneesFacebookEncodedModel'
import type { DataResponse, PagedDataResponse } from '@/models/api/DataResponseModel'

const restApiWithPage = api<IPageResponse<DonneesFacebookEncoded>>()
const restApi = api<DonneesFacebookEncoded>()
const httpClient = creerClientHttp()
const BASE_URL = '/donneesfacebookencodeds'

/** Helper to wrap response data in DonneesFacebookEncoded instances */
function wrapDonneesFacebookEncoded(
  response: DataResponse<DonneesFacebookEncoded> | PagedDataResponse<DonneesFacebookEncoded>,
) {
  if (Array.isArray(response.data)) {
    response.data = response.data.map((r) => new DonneesFacebookEncoded(r))
  } else if (response.data && typeof response.data === 'object') {
    response.data = new DonneesFacebookEncoded(response.data)
  }
  return response
}

/** GET all with pagination */
export async function getAll(
  pagination?: PaginationRequestParameter,
  sortFields?: SortFieldParameter[],
) {
  const request = new RequestModel(BASE_URL, pagination, sortFields)
  const response = await restApiWithPage.GET(request.buildRequestUrl())
  return wrapDonneesFacebookEncoded(
    RestResponse.handlePagedResponse<DonneesFacebookEncoded>(response),
  ) as PagedDataResponse<DonneesFacebookEncoded>
}

/** POST search with pagination */
export async function search(
  data: Partial<DonneesFacebookEncoded>,
  pagination?: PaginationRequestParameter,
  sortFields?: SortFieldParameter[],
) {
  const request = new RequestModel(BASE_URL + '/search', pagination, sortFields)
  const response = await restApiWithPage.POST(request.buildRequestUrl(), data)
  return wrapDonneesFacebookEncoded(
    RestResponse.handlePagedResponse<DonneesFacebookEncoded>(response),
  ) as PagedDataResponse<DonneesFacebookEncoded>
}

/** GET by ID */
export async function getById(id: number | string | undefined) {
  if (!id) throw new Error('getById: id is required')
  const response = await restApi.GET(BASE_URL + '/' + id)
  return wrapDonneesFacebookEncoded(
    RestResponse.handleDataResponse<DonneesFacebookEncoded>(response),
  ) as DataResponse<DonneesFacebookEncoded>
}

export async function create(data: Partial<DonneesFacebookEncoded>) {
  const response = await restApi.POST(BASE_URL, data)
  return wrapDonneesFacebookEncoded(
    RestResponse.handleDataResponse<DonneesFacebookEncoded>(response),
  ) as DataResponse<DonneesFacebookEncoded>
}

/** PUT update */
export async function update(
  id: number | string | undefined,
  data: Partial<DonneesFacebookEncoded>,
) {
  if (!id) throw new Error('update: id is required')
  const response = await restApi.PUT(BASE_URL + '/' + id, data)
  return wrapDonneesFacebookEncoded(
    RestResponse.handleDataResponse<DonneesFacebookEncoded>(response),
  ) as DataResponse<DonneesFacebookEncoded>
}

/** DELETE remove */
export async function remove(id: number | string | undefined) {
  if (!id) throw new Error('remove: id is required')
  const response = await restApi.DELETE(BASE_URL + '/' + id)
  return {
    success: response.returnCode === 1,
    error: response.returnCode !== 1 ? response.message : null,
  }
}
export async function exportCsv(
  donneesFacebookEncodeds: Partial<DonneesFacebookEncoded[]>,
): Promise<{ success: boolean; error: string | null }> {
  try {
    const response = await httpClient.post<Blob>(
      BASE_URL + '/export/csv',
      donneesFacebookEncodeds,
      {
        responseType: 'blob',
      },
    )
    const blob = response.data
    const contentDisposition = response.headers['content-disposition']
    triggerFileDownload(
      blob,
      getFilenameFromHeaders(contentDisposition, 'DonneesFacebookEncoded.csv'),
    )
    return {
      success: true,
      error: null,
    }
  } catch (error) {
    console.error('Error during CSV export:', error)
    return {
      success: false,
      error: error instanceof Error ? error.message : 'An unknown error occurred during export.',
    }
  }
}
