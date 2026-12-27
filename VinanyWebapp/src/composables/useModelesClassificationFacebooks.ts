import { ref, watch } from 'vue'
import {
  ModelesClassificationFacebook,
  ModelesClassificationFacebookFormDTO,
} from '@/models/ModelesClassificationFacebookModel'
import * as modelesClassificationFacebookService from '@/services/ModelesClassificationFacebookService'
import * as columnConfigService from '@/services/ColumnConfigService'
import { useLoading } from './useLoading'
import { PaginationRequestParameter, SortFieldParameter } from '@/models/api/RequestModel'
import { PaginationData } from '@/models/api/PageResponseModel'
import { useRouter } from 'vue-router'

export const DEFAULT_LIST_VIEW_FIELDS = ['id']

/**
 * Composable to manage ModelesClassificationFacebook entities including CRUD operations,
 * search, pagination, foreign key loading, and navigation.
 */
export function useModelesClassificationFacebooks() {
  /** List of all modelesClassificationFacebooks */
  const modelesClassificationFacebooks = ref<ModelesClassificationFacebook[]>([])

  /** Loading state management */
  const { loading, startLoading, stopLoading } = useLoading()

  /** Pagination information returned by API */
  const paginationData = ref(new PaginationData())

  /** Message for errors or notifications */
  const message = ref<string | null>(null)

  /** Vue router instance for navigation */
  const router = useRouter()

  const visibleListFields = ref<string[]>([...DEFAULT_LIST_VIEW_FIELDS])

  const savedLayoutMode = localStorage.getItem('layoutMode_modelesClassificationFacebook') as
    | 'list'
    | 'card'
    | null
  const layoutMode = ref<'list' | 'card'>(savedLayoutMode || 'list')

  watch(layoutMode, (newValue) => {
    localStorage.setItem('layoutMode_modelesClassificationFacebook', newValue)
  })

  /**
   * Handles API response by updating the modelesClassificationFacebooks and pagination
   * @param data Array of ModelesClassificationFacebook returned by the API
   * @param err Optional error message
   * @param pagination Optional pagination data
   */
  const handleResponse = (
    data: ModelesClassificationFacebook[],
    err: string | undefined,
    pagination?: PaginationData,
    concatData: boolean = false,
  ) => {
    if (err) {
      message.value = err
    }
    if (concatData) {
      modelesClassificationFacebooks.value = modelesClassificationFacebooks.value.concat(data)
    } else {
      modelesClassificationFacebooks.value = data
    }
    if (pagination !== undefined) {
      paginationData.value = new PaginationData(pagination)
    }
  }

  const loadColumnConfig = async () => {
    try {
      const response = await columnConfigService.getVisibleFields(
        'modelesClassificationFacebook',
        'list',
      )
      if (response.returnCode === 1 && response.data && response.data.length > 0) {
        visibleListFields.value = response.data
      }
    } catch (error) {
      console.warn(
        'Impossible de charger la config des colonnes, utilisation des valeurs par défaut.',
        error,
      )
    }
  }

  /** Sauvegarde la nouvelle configuration vers le serveur */
  const saveColumnConfig = async (fields: string[]) => {
    try {
      const response = await columnConfigService.updateVisibleFields(
        'modelesClassificationFacebook',
        'list',
        fields,
      )
      if (response.returnCode === 1) {
        visibleListFields.value = fields
        return { success: true, error: null }
      } else {
        return { success: false, error: response.message || 'Erreur lors de la sauvegarde' }
      }
    } catch (error) {
      return { success: false, error: 'Erreur réseau lors de la sauvegarde' }
    }
  }

  /** Rétablit les colonnes par défaut pour ce compte */
  const resetColumnConfig = async () => {
    try {
      const response = await columnConfigService.resetVisibleFields(
        'modelesClassificationFacebook',
        'list',
      )
      if (response.returnCode === 1 && response.data) {
        visibleListFields.value = response.data
        return { success: true, error: null }
      }
      return { success: false, error: response.message || 'Erreur lors du rétablissement' }
    } catch {
      return { success: false, error: 'Erreur réseau lors du rétablissement' }
    }
  }

  // Navigation functions
  /** Navigate to modelesClassificationFacebook detail view */
  const viewModelesClassificationFacebook = (
    modelesClassificationFacebook: ModelesClassificationFacebook,
  ) => {
    router.push({
      name: 'modelesClassificationFacebookdetailsview',
      params: { id: modelesClassificationFacebook.getKeyValue() },
    })
  }

  /** Navigate to modelesClassificationFacebook list view */
  const goToListView = () => {
    router.push({ path: '/modelesClassificationFacebooks' })
  }

  /** Navigate to modelesClassificationFacebook create form */
  const goToCreateFormView = () => {
    router.push({ path: '/modelesClassificationFacebooks/create' })
  }

  /** Navigate to modelesClassificationFacebook update form */
  const goToUpdateFormView = (modelesClassificationFacebook: ModelesClassificationFacebook) => {
    router.push({
      name: 'modelesClassificationFacebookupdateview',
      params: { id: modelesClassificationFacebook.getKeyValue() },
    })
  }

  /**
   * Delete a modelesClassificationFacebook by id
   * @param modelesClassificationFacebook ModelesClassificationFacebook object to delete
   */
  const deleteModelesClassificationFacebook = async (
    modelesClassificationFacebook: ModelesClassificationFacebook,
  ) => {
    const result = await modelesClassificationFacebookService.remove(
      modelesClassificationFacebook.getKeyValue(),
    )
    if (result.error) {
      message.value = result.error
    }
    return result
  }

  /**
   * Create a new modelesClassificationFacebook
   * @param modelesClassificationFacebookFormDTO ModelesClassificationFacebook object to create
   */
  const createModelesClassificationFacebook = async (
    modelesClassificationFacebookFormDTO: Partial<ModelesClassificationFacebookFormDTO>,
  ) => {
    const dto = new ModelesClassificationFacebookFormDTO(modelesClassificationFacebookFormDTO)
    const modelesClassificationFacebook: Partial<ModelesClassificationFacebook> =
      await dto.toEntity()
    const { data, error, errors } = await modelesClassificationFacebookService.create(
      modelesClassificationFacebook,
    )
    if (error) {
      message.value = error
    }
    return { data, errors }
  }

  /**
   * Update an existing modelesClassificationFacebook
   * @param modelesClassificationFacebookFormDTO ModelesClassificationFacebook object to update
   */
  const updateModelesClassificationFacebook = async (
    id: number | string,
    modelesClassificationFacebookFormDTO: Partial<ModelesClassificationFacebookFormDTO>,
  ) => {
    const dto = new ModelesClassificationFacebookFormDTO(modelesClassificationFacebookFormDTO)
    const modelesClassificationFacebook: Partial<ModelesClassificationFacebook> =
      await dto.toEntity()
    const { data, error } = await modelesClassificationFacebookService.update(
      id,
      modelesClassificationFacebook,
    )
    if (error) {
      message.value = error
    }
    return data
  }

  // API Requests
  /** Load all modelesClassificationFacebooks from the API */
  const loadModelesClassificationFacebooks = async (
    unpagined: boolean = false,
    pagination?: PaginationRequestParameter,
    sortFields?: SortFieldParameter[],
  ): Promise<void> => {
    message.value = null
    startLoading()
    const {
      data,
      error: err,
      pagination: paginationresult,
    } = await modelesClassificationFacebookService.getAll(pagination, sortFields)
    handleResponse(data, err, paginationresult)

    if (unpagined && modelesClassificationFacebooks.value.length > 0) {
      while (paginationData.value.hasNext()) {
        paginationData.value.nextPage()
        const {
          data: nextData,
          error: nextErr,
          pagination: nextPagination,
        } = await modelesClassificationFacebookService.getAll(
          paginationData.value.toParameter(),
          sortFields,
        )
        handleResponse(nextData, nextErr, nextPagination, true)
      }
    }
    stopLoading()
  }

  /**
   * Get a single modelesClassificationFacebook by id
   * @param id ModelesClassificationFacebook ID
   */
  const getModelesClassificationFacebookById = async (id: number | string) => {
    const result = await modelesClassificationFacebookService.getById(id)
    if (result.error) {
      message.value = result.error
    }
    return result
  }

  /**
   * Search modelesClassificationFacebooks with filters, pagination, and sorting
   * @param filters Partial ModelesClassificationFacebook object containing search filters
   * @param pagination Pagination request parameters
   * @param sortFields Array of fields to sort
   */
  const searchModelesClassificationFacebooks = async (
    unpagined: boolean = false,
    filters: Partial<ModelesClassificationFacebook>,
    pagination: PaginationRequestParameter,
    sortFields: SortFieldParameter[],
  ) => {
    message.value = null
    startLoading()
    const {
      data,
      error: err,
      pagination: paginationresult,
    } = await modelesClassificationFacebookService.search(filters, pagination, sortFields)
    handleResponse(data, err, paginationresult)

    if (unpagined) {
      while (paginationData.value.hasNext()) {
        paginationData.value.nextPage()
        const {
          data: nextData,
          error: nextErr,
          pagination: nextPagination,
        } = await modelesClassificationFacebookService.search(
          filters,
          paginationData.value.toParameter(),
          sortFields,
        )
        handleResponse(nextData, nextErr, nextPagination, true)
      }
    }
    stopLoading()
  }

  const exportModelesClassificationFacebooksToCsv = async (
    data: Partial<ModelesClassificationFacebook[]>,
  ) => {
    console.log('Exporting ModelesClassificationFacebook to CSV', data)
    await modelesClassificationFacebookService.exportCsv(data)
  }

  /** Getter for pagination data */
  const getPaginationData = () => paginationData.value

  return {
    // state
    modelesClassificationFacebooks,
    loading,
    message,
    paginationData,
    layoutMode,

    // State & function of column configuration
    visibleListFields,
    loadColumnConfig,
    saveColumnConfig,
    resetColumnConfig,

    // Actions
    getPaginationData,
    exportModelesClassificationFacebooksToCsv,
    loadModelesClassificationFacebooks,
    searchModelesClassificationFacebooks,
    getModelesClassificationFacebookById,
    viewModelesClassificationFacebook,
    goToListView,
    goToCreateFormView,
    goToUpdateFormView,
    deleteModelesClassificationFacebook,
    createModelesClassificationFacebook,
    updateModelesClassificationFacebook,
  }
}
