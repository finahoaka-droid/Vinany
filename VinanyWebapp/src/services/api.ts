import type { AxiosRequestConfig } from 'axios'
import type { AxiosError } from 'axios'
import { creerClientHttp } from '@/services/http'
import RestResponse from '@/models/api/RestResponseModel.ts'
const instance = creerClientHttp()
export default function api<T>() {
  async function request(config: AxiosRequestConfig): Promise<RestResponse<T>> {
    try {
      const response = await instance.request(config)
      return RestResponse.fromJson<T>(response.data)
    } catch (error: unknown) {
      if ((error as AxiosError).response) {
        return RestResponse.fromJson<T>((error as AxiosError).response?.data)
      }
      throw error
    }
  }

  const GET = (url: string, config?: AxiosRequestConfig) => {
    return request({ ...config, method: 'get', url })
  }

  const POST = (url: string, data?: unknown, config?: AxiosRequestConfig) => {
    return request({ ...config, method: 'post', url, data })
  }

  const PUT = (url: string, data?: unknown, config?: AxiosRequestConfig) => {
    return request({ ...config, method: 'put', url, data })
  }

  const DELETE = (url: string, config?: AxiosRequestConfig) => {
    return request({ ...config, method: 'delete', url })
  }

  const PATCH = (url: string, data?: unknown, config?: AxiosRequestConfig) => {
    return request({ ...config, method: 'patch', url, data })
  }

  return {
    GET,
    POST,
    PUT,
    DELETE,
    PATCH,
  }
}
