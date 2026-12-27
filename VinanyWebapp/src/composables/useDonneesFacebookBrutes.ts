import { ref, watch } from 'vue'
import {
  DonneesFacebookBrute,
  DonneesFacebookBruteFormDTO,
} from '@/models/DonneesFacebookBruteModel'
import * as donneesFacebookBruteService from '@/services/DonneesFacebookBruteService'
import * as columnConfigService from '@/services/ColumnConfigService'
import { useLoading } from './useLoading'
import { PaginationRequestParameter, SortFieldParameter } from '@/models/api/RequestModel'
import { PaginationData } from '@/models/api/PageResponseModel'
import { useRouter } from 'vue-router'

export const DEFAULT_LIST_VIEW_FIELDS = ['id']

/**
 * Composable to manage DonneesFacebookBrute entities including CRUD operations,
 * search, pagination, foreign key loading, and navigation.
 */
export function useDonneesFacebookBrutes() {
  /** List of all donneesFacebookBrutes */
  const donneesFacebookBrutes = ref<DonneesFacebookBrute[]>([])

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
  const savedLayoutMode = localStorage.getItem('layoutMode_donneesFacebookBrute') as
    | 'list'
    | 'card'
    | null
  const layoutMode = ref<'list' | 'card'>(savedLayoutMode || 'list')

  watch(layoutMode, (newValue) => {
    localStorage.setItem('layoutMode_donneesFacebookBrute', newValue)
  })

  /**
   * Handles API response by updating the donneesFacebookBrutes and pagination
   * @param data Array of DonneesFacebookBrute returned by the API
   * @param err Optional error message
   * @param pagination Optional pagination data
   */
  const handleResponse = (
    data: DonneesFacebookBrute[],
    err: string | undefined,
    pagination?: PaginationData,
    concatData: boolean = false,
  ) => {
    if (err) {
      message.value = err
    }
    if (concatData) {
      donneesFacebookBrutes.value = donneesFacebookBrutes.value.concat(data)
    } else {
      donneesFacebookBrutes.value = data
    }
    if (pagination !== undefined) {
      paginationData.value = new PaginationData(pagination)
    }
  }

  const loadColumnConfig = async () => {
    try {
      const response = await columnConfigService.getVisibleFields('donneesFacebookBrute', 'list')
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
        'donneesFacebookBrute',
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
      const response = await columnConfigService.resetVisibleFields('donneesFacebookBrute', 'list')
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
  /** Navigate to donneesFacebookBrute detail view */
  const viewDonneesFacebookBrute = (donneesFacebookBrute: DonneesFacebookBrute) => {
    router.push({
      name: 'donneesFacebookBrutedetailsview',
      params: { id: donneesFacebookBrute.getKeyValue() },
    })
  }

  /** Navigate to donneesFacebookBrute list view */
  const goToListView = () => {
    router.push({ path: '/donneesFacebookBrutes' })
  }

  /** Navigate to donneesFacebookBrute create form */
  const goToCreateFormView = () => {
    router.push({ path: '/donneesFacebookBrutes/create' })
  }

  /** Navigate to donneesFacebookBrute update form */
  const goToUpdateFormView = (donneesFacebookBrute: DonneesFacebookBrute) => {
    router.push({
      name: 'donneesFacebookBruteupdateview',
      params: { id: donneesFacebookBrute.getKeyValue() },
    })
  }

  /**
   * Delete a donneesFacebookBrute by id
   * @param donneesFacebookBrute DonneesFacebookBrute object to delete
   */
  const deleteDonneesFacebookBrute = async (donneesFacebookBrute: DonneesFacebookBrute) => {
    const result = await donneesFacebookBruteService.remove(donneesFacebookBrute.getKeyValue())
    if (result.error) {
      message.value = result.error
    }
    return result
  }

  /**
   * Create a new donneesFacebookBrute
   * @param donneesFacebookBruteFormDTO DonneesFacebookBrute object to create
   */
  const createDonneesFacebookBrute = async (
    donneesFacebookBruteFormDTO: Partial<DonneesFacebookBruteFormDTO>,
  ) => {
    const dto = new DonneesFacebookBruteFormDTO(donneesFacebookBruteFormDTO)
    const donneesFacebookBrute: Partial<DonneesFacebookBrute> = await dto.toEntity()
    const { data, error, errors } = await donneesFacebookBruteService.create(donneesFacebookBrute)
    if (error) {
      message.value = error
    }
    return { data, errors }
  }

  /**
   * Update an existing donneesFacebookBrute
   * @param donneesFacebookBruteFormDTO DonneesFacebookBrute object to update
   */
  const updateDonneesFacebookBrute = async (
    id: number | string,
    donneesFacebookBruteFormDTO: Partial<DonneesFacebookBruteFormDTO>,
  ) => {
    const dto = new DonneesFacebookBruteFormDTO(donneesFacebookBruteFormDTO)
    const donneesFacebookBrute: Partial<DonneesFacebookBrute> = await dto.toEntity()
    const { data, error } = await donneesFacebookBruteService.update(id, donneesFacebookBrute)
    if (error) {
      message.value = error
    }
    return data
  }

  // API Requests
  /** Load all donneesFacebookBrutes from the API */
  const loadDonneesFacebookBrutes = async (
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
    } = await donneesFacebookBruteService.getAll(pagination, sortFields)
    handleResponse(data, err, paginationresult)

    if (unpagined && donneesFacebookBrutes.value.length > 0) {
      while (paginationData.value.hasNext()) {
        paginationData.value.nextPage()
        const {
          data: nextData,
          error: nextErr,
          pagination: nextPagination,
        } = await donneesFacebookBruteService.getAll(paginationData.value.toParameter(), sortFields)
        handleResponse(nextData, nextErr, nextPagination, true)
      }
    }
    stopLoading()
  }

  /**
   * Get a single donneesFacebookBrute by id
   * @param id DonneesFacebookBrute ID
   */
  const getDonneesFacebookBruteById = async (id: number | string) => {
    const result = await donneesFacebookBruteService.getById(id)
    if (result.error) {
      message.value = result.error
    }
    return result
  }

  /**
   * Search donneesFacebookBrutes with filters, pagination, and sorting
   * @param filters Partial DonneesFacebookBrute object containing search filters
   * @param pagination Pagination request parameters
   * @param sortFields Array of fields to sort
   */
  const searchDonneesFacebookBrutes = async (
    unpagined: boolean = false,
    filters: Partial<DonneesFacebookBrute>,
    pagination: PaginationRequestParameter,
    sortFields: SortFieldParameter[],
  ) => {
    message.value = null
    startLoading()
    const {
      data,
      error: err,
      pagination: paginationresult,
    } = await donneesFacebookBruteService.search(filters, pagination, sortFields)
    handleResponse(data, err, paginationresult)

    if (unpagined) {
      while (paginationData.value.hasNext()) {
        paginationData.value.nextPage()
        const {
          data: nextData,
          error: nextErr,
          pagination: nextPagination,
        } = await donneesFacebookBruteService.search(
          filters,
          paginationData.value.toParameter(),
          sortFields,
        )
        handleResponse(nextData, nextErr, nextPagination, true)
      }
    }
    stopLoading()
  }
  const exportDonneesFacebookBrutesToCsv = async (data: Partial<DonneesFacebookBrute[]>) => {
    console.log('Exporting DonneesFacebookBrute to CSV', data)
    await donneesFacebookBruteService.exportCsv(data)
  }

  /** Getter for pagination data */
  const getPaginationData = () => paginationData.value

  return {
    // state
    donneesFacebookBrutes,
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
    exportDonneesFacebookBrutesToCsv,
    loadDonneesFacebookBrutes,
    searchDonneesFacebookBrutes,
    getDonneesFacebookBruteById,
    viewDonneesFacebookBrute,
    goToListView,
    goToCreateFormView,
    goToUpdateFormView,
    deleteDonneesFacebookBrute,
    createDonneesFacebookBrute,
    updateDonneesFacebookBrute,
  }
}
