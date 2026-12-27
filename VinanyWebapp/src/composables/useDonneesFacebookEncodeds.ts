import { ref, watch } from 'vue'
import {
  DonneesFacebookEncoded,
  DonneesFacebookEncodedFormDTO,
} from '@/models/DonneesFacebookEncodedModel'
import * as donneesFacebookEncodedService from '@/services/DonneesFacebookEncodedService'
import * as columnConfigService from '@/services/ColumnConfigService'
import { useLoading } from './useLoading'
import { PaginationRequestParameter, SortFieldParameter } from '@/models/api/RequestModel'
import { PaginationData } from '@/models/api/PageResponseModel'
import { useRouter } from 'vue-router'

export const DEFAULT_LIST_VIEW_FIELDS = ['id']

/**
 * Composable to manage DonneesFacebookEncoded entities including CRUD operations,
 * search, pagination, foreign key loading, and navigation.
 */
export function useDonneesFacebookEncodeds() {
  /** List of all donneesFacebookEncodeds */
  const donneesFacebookEncodeds = ref<DonneesFacebookEncoded[]>([])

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
  const savedLayoutMode = localStorage.getItem('layoutMode_donneesFacebookEncoded') as
    | 'list'
    | 'card'
    | null
  const layoutMode = ref<'list' | 'card'>(savedLayoutMode || 'list')

  watch(layoutMode, (newValue) => {
    localStorage.setItem('layoutMode_donneesFacebookEncoded', newValue)
  })

  /**
   * Handles API response by updating the donneesFacebookEncodeds and pagination
   * @param data Array of DonneesFacebookEncoded returned by the API
   * @param err Optional error message
   * @param pagination Optional pagination data
   */
  const handleResponse = (
    data: DonneesFacebookEncoded[],
    err: string | undefined,
    pagination?: PaginationData,
    concatData: boolean = false,
  ) => {
    if (err) {
      message.value = err
    }
    if (concatData) {
      donneesFacebookEncodeds.value = donneesFacebookEncodeds.value.concat(data)
    } else {
      donneesFacebookEncodeds.value = data
    }
    if (pagination !== undefined) {
      paginationData.value = new PaginationData(pagination)
    }
  }

  const loadColumnConfig = async () => {
    try {
      const response = await columnConfigService.getVisibleFields('donneesFacebookEncoded', 'list')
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
        'donneesFacebookEncoded',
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
        'donneesFacebookEncoded',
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
  /** Navigate to donneesFacebookEncoded detail view */
  const viewDonneesFacebookEncoded = (donneesFacebookEncoded: DonneesFacebookEncoded) => {
    router.push({
      name: 'donneesFacebookEncodeddetailsview',
      params: { id: donneesFacebookEncoded.getKeyValue() },
    })
  }

  /** Navigate to donneesFacebookEncoded list view */
  const goToListView = () => {
    router.push({ path: '/donneesFacebookEncodeds' })
  }

  /** Navigate to donneesFacebookEncoded create form */
  const goToCreateFormView = () => {
    router.push({ path: '/donneesFacebookEncodeds/create' })
  }

  /** Navigate to donneesFacebookEncoded update form */
  const goToUpdateFormView = (donneesFacebookEncoded: DonneesFacebookEncoded) => {
    router.push({
      name: 'donneesFacebookEncodedupdateview',
      params: { id: donneesFacebookEncoded.getKeyValue() },
    })
  }

  /**
   * Delete a donneesFacebookEncoded by id
   * @param donneesFacebookEncoded DonneesFacebookEncoded object to delete
   */
  const deleteDonneesFacebookEncoded = async (donneesFacebookEncoded: DonneesFacebookEncoded) => {
    const result = await donneesFacebookEncodedService.remove(donneesFacebookEncoded.getKeyValue())
    if (result.error) {
      message.value = result.error
    }
    return result
  }

  /**
   * Create a new donneesFacebookEncoded
   * @param donneesFacebookEncodedFormDTO DonneesFacebookEncoded object to create
   */
  const createDonneesFacebookEncoded = async (
    donneesFacebookEncodedFormDTO: Partial<DonneesFacebookEncodedFormDTO>,
  ) => {
    const dto = new DonneesFacebookEncodedFormDTO(donneesFacebookEncodedFormDTO)
    const donneesFacebookEncoded: Partial<DonneesFacebookEncoded> = await dto.toEntity()
    const { data, error, errors } =
      await donneesFacebookEncodedService.create(donneesFacebookEncoded)
    if (error) {
      message.value = error
    }
    return { data, errors }
  }

  /**
   * Update an existing donneesFacebookEncoded
   * @param donneesFacebookEncodedFormDTO DonneesFacebookEncoded object to update
   */
  const updateDonneesFacebookEncoded = async (
    id: number | string,
    donneesFacebookEncodedFormDTO: Partial<DonneesFacebookEncodedFormDTO>,
  ) => {
    const dto = new DonneesFacebookEncodedFormDTO(donneesFacebookEncodedFormDTO)
    const donneesFacebookEncoded: Partial<DonneesFacebookEncoded> = await dto.toEntity()
    const { data, error } = await donneesFacebookEncodedService.update(id, donneesFacebookEncoded)
    if (error) {
      message.value = error
    }
    return data
  }

  // API Requests
  /** Load all donneesFacebookEncodeds from the API */
  const loadDonneesFacebookEncodeds = async (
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
    } = await donneesFacebookEncodedService.getAll(pagination, sortFields)
    handleResponse(data, err, paginationresult)

    if (unpagined && donneesFacebookEncodeds.value.length > 0) {
      while (paginationData.value.hasNext()) {
        paginationData.value.nextPage()
        const {
          data: nextData,
          error: nextErr,
          pagination: nextPagination,
        } = await donneesFacebookEncodedService.getAll(
          paginationData.value.toParameter(),
          sortFields,
        )
        handleResponse(nextData, nextErr, nextPagination, true)
      }
    }
    stopLoading()
  }

  /**
   * Get a single donneesFacebookEncoded by id
   * @param id DonneesFacebookEncoded ID
   */
  const getDonneesFacebookEncodedById = async (id: number | string) => {
    const result = await donneesFacebookEncodedService.getById(id)
    if (result.error) {
      message.value = result.error
    }
    return result
  }

  /**
   * Search donneesFacebookEncodeds with filters, pagination, and sorting
   * @param filters Partial DonneesFacebookEncoded object containing search filters
   * @param pagination Pagination request parameters
   * @param sortFields Array of fields to sort
   */
  const searchDonneesFacebookEncodeds = async (
    unpagined: boolean = false,
    filters: Partial<DonneesFacebookEncoded>,
    pagination: PaginationRequestParameter,
    sortFields: SortFieldParameter[],
  ) => {
    message.value = null
    startLoading()
    const {
      data,
      error: err,
      pagination: paginationresult,
    } = await donneesFacebookEncodedService.search(filters, pagination, sortFields)
    handleResponse(data, err, paginationresult)

    if (unpagined) {
      while (paginationData.value.hasNext()) {
        paginationData.value.nextPage()
        const {
          data: nextData,
          error: nextErr,
          pagination: nextPagination,
        } = await donneesFacebookEncodedService.search(
          filters,
          paginationData.value.toParameter(),
          sortFields,
        )
        handleResponse(nextData, nextErr, nextPagination, true)
      }
    }
    stopLoading()
  }
  const exportDonneesFacebookEncodedsToCsv = async (data: Partial<DonneesFacebookEncoded[]>) => {
    console.log('Exporting DonneesFacebookEncoded to CSV', data)
    await donneesFacebookEncodedService.exportCsv(data)
  }

  /** Getter for pagination data */
  const getPaginationData = () => paginationData.value

  return {
    // state
    donneesFacebookEncodeds,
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
    exportDonneesFacebookEncodedsToCsv,
    loadDonneesFacebookEncodeds,
    searchDonneesFacebookEncodeds,
    getDonneesFacebookEncodedById,
    viewDonneesFacebookEncoded,
    goToListView,
    goToCreateFormView,
    goToUpdateFormView,
    deleteDonneesFacebookEncoded,
    createDonneesFacebookEncoded,
    updateDonneesFacebookEncoded,
  }
}
