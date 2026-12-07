<template>
  <!-- View Switcher : Affiche dynamiquement le composant selon le mode -->
  <component
    :is="currentLayoutComponent"
    :data="data"
    :message="message"
    :loading="loading"
    :visible-fields="visibleFields"
    :view-action="viewAction"
    :edit-action="editAction"
    :remove-action="removeAction"
    @request:refresh="$emit('request:refresh')"
    @sortby="$emit('sortby', $event)"
    @request-view="viewDonneesFacebookEncoded"
    @request-delete="openDeletePopup"
    @request-update="goToUpdateFormView"
  />

  <!-- Delete confirmation popup (Partagé) -->
  <DeleteConfirmationPopup
    :visible="deletePopup"
    :message="$t('confirmation.delete')"
    @confirm="confirmDelete"
    @cancel="closePopup"
  />
</template>

<script setup lang="ts">
import DonneesFacebookEncodedTable from './DonneesFacebookEncodedTable.vue'
import DonneesFacebookEncodedGrid from './DonneesFacebookEncodedGrid.vue'
import { useDonneesFacebookEncodeds } from '@/composables/useDonneesFacebookEncodeds'
import { DonneesFacebookEncoded } from '@/models/DonneesFacebookEncodedModel'
import { usePopup } from '@/composables/usePopup'
import DeleteConfirmationPopup from '@/components/popup/DeleteConfirmationPopup.vue'
import { ref, computed, type PropType, type Component } from 'vue'
import { SortFieldParameter } from '@/models/api/RequestModel'

const props = defineProps({
  data: { type: Array as PropType<DonneesFacebookEncoded[]>, required: true },
  message: String,
  loading: { type: Boolean, default: false },
  viewAction: { type: Boolean, default: true },
  editAction: { type: Boolean, default: true },
  removeAction: { type: Boolean, default: true },
  visibleFields: { type: Array as PropType<string[]>, default: () => [] },
  layoutMode: { type: String as PropType<'list' | 'card'>, default: 'list' },
})

const emit = defineEmits<{
  (e: 'request:refresh'): void
  (e: 'sortby', sortData: SortFieldParameter): void
}>()

// Ajouter un nouveau mode = ajouter une seule ligne ici
const layoutComponents: Record<string, Component> = {
  list: DonneesFacebookEncodedTable,
  card: DonneesFacebookEncodedGrid,
  // Exemples futurs :
  // kanban: DonneesFacebookEncodedKanban,
  // timeline: DonneesFacebookEncodedTimeline,
}

// Fallback sur DonneesFacebookEncodedTable si le mode n'existe pas (sécurité)
const currentLayoutComponent = computed<Component>(
  () => layoutComponents[props.layoutMode] ?? DonneesFacebookEncodedTable,
)

const selectedEntity = ref<DonneesFacebookEncoded>()
const { visible: deletePopup, closePopup } = usePopup(false)
const { deleteDonneesFacebookEncoded, viewDonneesFacebookEncoded, goToUpdateFormView } =
  useDonneesFacebookEncodeds()

const openDeletePopup = (entity: DonneesFacebookEncoded) => {
  if (!entity) return
  selectedEntity.value = entity
  deletePopup.value = true
}

const confirmDelete = async () => {
  const { success, error } = await deleteDonneesFacebookEncoded(selectedEntity.value!)
  if (success) {
    deletePopup.value = false
    emit('request:refresh')
  } else {
    console.error(error)
  }
}
</script>
<style scoped></style>
