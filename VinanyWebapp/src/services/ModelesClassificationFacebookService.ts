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
import { ModelesClassificationFacebook } from '@/models/ModelesClassificationFacebookModel'
import type { DataResponse, PagedDataResponse } from '@/models/api/DataResponseModel'

const restApiWithPage = api<IPageResponse<ModelesClassificationFacebook>>()
const restApi = api<ModelesClassificationFacebook>()
const httpClient = creerClientHttp()
const BASE_URL = '/modelesclassificationfacebooks'

/** Helper to wrap response data in ModelesClassificationFacebook instances */
function wrapModelesClassificationFacebook(
  response:
    | DataResponse<ModelesClassificationFacebook>
    | PagedDataResponse<ModelesClassificationFacebook>,
) {
  if (Array.isArray(response.data)) {
    response.data = response.data.map((r) => new ModelesClassificationFacebook(r))
  } else if (response.data && typeof response.data === 'object') {
    response.data = new ModelesClassificationFacebook(response.data)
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
  return wrapModelesClassificationFacebook(
    RestResponse.handlePagedResponse<ModelesClassificationFacebook>(response),
  ) as PagedDataResponse<ModelesClassificationFacebook>
}

/** POST search with pagination */
export async function search(
  data: Partial<ModelesClassificationFacebook>,
  pagination?: PaginationRequestParameter,
  sortFields?: SortFieldParameter[],
) {
  const request = new RequestModel(BASE_URL + '/search', pagination, sortFields)
  const response = await restApiWithPage.POST(request.buildRequestUrl(), data)
  return wrapModelesClassificationFacebook(
    RestResponse.handlePagedResponse<ModelesClassificationFacebook>(response),
  ) as PagedDataResponse<ModelesClassificationFacebook>
}

/** GET by ID */
export async function getById(id: number | string | undefined) {
  if (!id) throw new Error('getById: id is required')
  const response = await restApi.GET(BASE_URL + '/' + id)
  return wrapModelesClassificationFacebook(
    RestResponse.handleDataResponse<ModelesClassificationFacebook>(response),
  ) as DataResponse<ModelesClassificationFacebook>
}

export async function create(data: Partial<ModelesClassificationFacebook>) {
  const response = await restApi.POST(BASE_URL, data)
  return wrapModelesClassificationFacebook(
    RestResponse.handleDataResponse<ModelesClassificationFacebook>(response),
  ) as DataResponse<ModelesClassificationFacebook>
}

/** PUT update */
export async function update(
  id: number | string | undefined,
  data: Partial<ModelesClassificationFacebook>,
) {
  if (!id) throw new Error('update: id is required')
  const response = await restApi.PUT(BASE_URL + '/' + id, data)
  return wrapModelesClassificationFacebook(
    RestResponse.handleDataResponse<ModelesClassificationFacebook>(response),
  ) as DataResponse<ModelesClassificationFacebook>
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
  modelesClassificationFacebooks: Partial<ModelesClassificationFacebook[]>,
): Promise<{ success: boolean; error: string | null }> {
  try {
    const response = await httpClient.post<Blob>(
      BASE_URL + '/export/csv',
      modelesClassificationFacebooks,
      {
        responseType: 'blob',
      },
    )
    const blob = response.data
    const contentDisposition = response.headers['content-disposition']
    triggerFileDownload(
      blob,
      getFilenameFromHeaders(contentDisposition, 'ModelesClassificationFacebook.csv'),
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
