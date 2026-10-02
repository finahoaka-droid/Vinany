import { ref, watch } from 'vue'
import {
  ModelesRegressionFacebook,
  ModelesRegressionFacebookFormDTO,
} from '@/models/ModelesRegressionFacebookModel'
import * as modelesRegressionFacebookService from '@/services/ModelesRegressionFacebookService'
import * as columnConfigService from '@/services/ColumnConfigService'
import { useLoading } from './useLoading'
import { PaginationRequestParameter, SortFieldParameter } from '@/models/api/RequestModel'
import { PaginationData } from '@/models/api/PageResponseModel'
import { useRouter } from 'vue-router'

export const DEFAULT_LIST_VIEW_FIELDS = ['id']

/**
 * Composable to manage ModelesRegressionFacebook entities including CRUD operations,
 * search, pagination, foreign key loading, and navigation.
 */
export function useModelesRegressionFacebooks() {
  /** List of all modelesRegressionFacebooks */
  const modelesRegressionFacebooks = ref<ModelesRegressionFacebook[]>([])

  /** Loading state management */
  const { loading, startLoading, stopLoading } = useLoading()

  /** Pagination information returned by API */
  const paginationData = ref(new PaginationData())

  /** Message for errors or notifications */
  const message = ref<string | null>(null)

  /** Vue router instance for navigation */
  const router = useRouter()

  const visibleListFields = ref<string[]>([...DEFAULT_LIST_VIEW_FIELDS])

  // On utilise une clé spécifique à l'entité pour plus de flexibilité future
  const savedLayoutMode = localStorage.getItem('layoutMode_modelesRegressionFacebook') as
    | 'list'
    | 'card'
    | null
  const layoutMode = ref<'list' | 'card'>(savedLayoutMode || 'list')

  watch(layoutMode, (newValue) => {
    localStorage.setItem('layoutMode_modelesRegressionFacebook', newValue)
  })

  /**
   * Handles API response by updating the modelesRegressionFacebooks and pagination
   * @param data Array of ModelesRegressionFacebook returned by the API
   * @param err Optional error message
   * @param pagination Optional pagination data
   */
  const handleResponse = (
    data: ModelesRegressionFacebook[],
    err: string | undefined,
    pagination?: PaginationData,
    concatData: boolean = false,
  ) => {
    if (err) {
      message.value = err
    }
    if (concatData) {
      modelesRegressionFacebooks.value = modelesRegressionFacebooks.value.concat(data)
    } else {
      modelesRegressionFacebooks.value = data
    }
    if (pagination !== undefined) {
      paginationData.value = new PaginationData(pagination)
    }
  }

  const loadColumnConfig = async () => {
    try {
      const response = await columnConfigService.getVisibleFields(
        'modelesRegressionFacebook',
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
        'modelesRegressionFacebook',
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

  // Navigation functions
  /** Navigate to modelesRegressionFacebook detail view */
  const viewModelesRegressionFacebook = (modelesRegressionFacebook: ModelesRegressionFacebook) => {
    router.push({
      name: 'modelesRegressionFacebookdetailsview',
      params: { id: modelesRegressionFacebook.getKeyValue() },
    })
  }

  /** Navigate to modelesRegressionFacebook list view */
  const goToListView = () => {
    router.push({ path: '/modelesRegressionFacebooks' })
  }

  /** Navigate to modelesRegressionFacebook create form */
  const goToCreateFormView = () => {
    router.push({ path: '/modelesRegressionFacebooks/create' })
  }

  /** Navigate to modelesRegressionFacebook update form */
  const goToUpdateFormView = (modelesRegressionFacebook: ModelesRegressionFacebook) => {
    router.push({
      name: 'modelesRegressionFacebookupdateview',
      params: { id: modelesRegressionFacebook.getKeyValue() },
    })
  }

  /**
   * Delete a modelesRegressionFacebook by id
   * @param modelesRegressionFacebook ModelesRegressionFacebook object to delete
   */
  const deleteModelesRegressionFacebook = async (
    modelesRegressionFacebook: ModelesRegressionFacebook,
  ) => {
    const result = await modelesRegressionFacebookService.remove(
      modelesRegressionFacebook.getKeyValue(),
    )
    if (result.error) {
      message.value = result.error
    }
    return result
  }

  /**
   * Create a new modelesRegressionFacebook
   * @param modelesRegressionFacebookFormDTO ModelesRegressionFacebook object to create
   */
  const createModelesRegressionFacebook = async (
    modelesRegressionFacebookFormDTO: Partial<ModelesRegressionFacebookFormDTO>,
  ) => {
    const dto = new ModelesRegressionFacebookFormDTO(modelesRegressionFacebookFormDTO)
    const modelesRegressionFacebook: Partial<ModelesRegressionFacebook> = await dto.toEntity()
    const { data, error, errors } =
      await modelesRegressionFacebookService.create(modelesRegressionFacebook)
    if (error) {
      message.value = error
    }
    return { data, errors }
  }

  /**
   * Update an existing modelesRegressionFacebook
   * @param modelesRegressionFacebookFormDTO ModelesRegressionFacebook object to update
   */
  const updateModelesRegressionFacebook = async (
    id: number | string,
    modelesRegressionFacebookFormDTO: Partial<ModelesRegressionFacebookFormDTO>,
  ) => {
    const dto = new ModelesRegressionFacebookFormDTO(modelesRegressionFacebookFormDTO)
    const modelesRegressionFacebook: Partial<ModelesRegressionFacebook> = await dto.toEntity()
    const { data, error } = await modelesRegressionFacebookService.update(
      id,
      modelesRegressionFacebook,
    )
    if (error) {
      message.value = error
    }
    return data
  }

  // API Requests
  /** Load all modelesRegressionFacebooks from the API */
  const loadModelesRegressionFacebooks = async (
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
    } = await modelesRegressionFacebookService.getAll(pagination, sortFields)
    handleResponse(data, err, paginationresult)

    if (unpagined && modelesRegressionFacebooks.value.length > 0) {
      while (paginationData.value.hasNext()) {
        paginationData.value.nextPage()
        const {
          data: nextData,
          error: nextErr,
          pagination: nextPagination,
        } = await modelesRegressionFacebookService.getAll(
          paginationData.value.toParameter(),
          sortFields,
        )
        handleResponse(nextData, nextErr, nextPagination, true)
      }
    }
    stopLoading()
  }

  /**
   * Get a single modelesRegressionFacebook by id
   * @param id ModelesRegressionFacebook ID
   */
  const getModelesRegressionFacebookById = async (id: number | string) => {
    const result = await modelesRegressionFacebookService.getById(id)
    if (result.error) {
      message.value = result.error
    }
    return result
  }

  /**
   * Search modelesRegressionFacebooks with filters, pagination, and sorting
   * @param filters Partial ModelesRegressionFacebook object containing search filters
   * @param pagination Pagination request parameters
   * @param sortFields Array of fields to sort
   */
  const searchModelesRegressionFacebooks = async (
    unpagined: boolean = false,
    filters: Partial<ModelesRegressionFacebook>,
    pagination: PaginationRequestParameter,
    sortFields: SortFieldParameter[],
  ) => {
    message.value = null
    startLoading()
    const {
      data,
      error: err,
      pagination: paginationresult,
    } = await modelesRegressionFacebookService.search(filters, pagination, sortFields)
    handleResponse(data, err, paginationresult)

    if (unpagined) {
      while (paginationData.value.hasNext()) {
        paginationData.value.nextPage()
        const {
          data: nextData,
          error: nextErr,
          pagination: nextPagination,
        } = await modelesRegressionFacebookService.search(
          filters,
          paginationData.value.toParameter(),
          sortFields,
        )
        handleResponse(nextData, nextErr, nextPagination, true)
      }
    }
    stopLoading()
  }
  const exportModelesRegressionFacebooksToCsv = async (
    data: Partial<ModelesRegressionFacebook[]>,
  ) => {
    console.log('Exporting ModelesRegressionFacebook to CSV', data)
    await modelesRegressionFacebookService.exportCsv(data)
  }

  /** Getter for pagination data */
  const getPaginationData = () => paginationData.value

  return {
    // state
    modelesRegressionFacebooks,
    loading,
    message,
    paginationData,
    layoutMode,

    // State & function of column configuration
    visibleListFields,
    loadColumnConfig,
    saveColumnConfig,

    // Actions
    getPaginationData,
    exportModelesRegressionFacebooksToCsv,
    loadModelesRegressionFacebooks,
    searchModelesRegressionFacebooks,
    getModelesRegressionFacebookById,
    viewModelesRegressionFacebook,
    goToListView,
    goToCreateFormView,
    goToUpdateFormView,
    deleteModelesRegressionFacebook,
    createModelesRegressionFacebook,
    updateModelesRegressionFacebook,
  }
}
