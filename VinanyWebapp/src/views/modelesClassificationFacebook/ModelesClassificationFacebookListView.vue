<template>
  <div class="w-full">
    <!-- Header -->
    <div class="mb-6 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
      <h3 class="text-2xl font-bold tracking-tight text-base-content sm:text-3xl">
        {{ $t('entity.nav', { entity: 'ModelesClassificationFacebook' }) }}
        <span class="text-base-content/50 font-normal"> {{ $t('entity.list.nav') }}</span>
      </h3>
      <div class="flex flex-wrap items-center gap-3">
        <!-- Composant réutilisable pour le basculement de vue -->
        <LayoutSwitcher v-model="layoutMode" />

        <!-- <GenesisButton
          title="Create new modelesClassificationFacebook"
          @click="goToCreateFormView"
          class="btn-secondary h-auto min-h-10 w-full whitespace-normal sm:w-auto"
        >
          <PlusIcon />
          {{ $t('button.addEntity', { entity: 'ModelesClassificationFacebook' }) }}
        </GenesisButton> -->
      </div>
    </div>

    <!-- Table -->
    <EntityTable
      :entity-model="{}"
      :entity-search-fields="searchFields"
      :searchFn="searchModelesClassificationFacebooks"
      :getPaginationData="getPaginationData"
      :listComponent="ModelesClassificationFacebookList"
      :entities="modelesClassificationFacebooks"
      :message="message"
      :visible-fields="visibleListFields"
      :layout-mode="layoutMode"
      @update:visible-fields="handleUpdateVisibleFields"
      @reset:visible-fields="handleResetVisibleFields"
      @export:csv="onExport"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import type { EntitySearchField } from '@/models/EntityModel'
import { ModelesClassificationFacebook } from '@/models/ModelesClassificationFacebookModel'
import ModelesClassificationFacebookList from '@/entities/modelesClassificationFacebook/ModelesClassificationFacebookList.vue'
import EntityTable from '@/components/table/EntityTable.vue'
import LayoutSwitcher from '@/components/button/LayoutSwitcher.vue'
import { useModelesClassificationFacebooks } from '@/composables/useModelesClassificationFacebooks'
import GenesisButton from '@/components/button/GenesisButton.vue'
import PlusIcon from '@/components/icons/PlusIcon.vue'

const {
  modelesClassificationFacebooks,
  searchModelesClassificationFacebooks,
  message,
  getPaginationData,
  goToCreateFormView,
  exportModelesClassificationFacebooksToCsv,
  visibleListFields,
  loadColumnConfig,
  saveColumnConfig,
  resetColumnConfig,
  layoutMode,
} = useModelesClassificationFacebooks()

const searchFields = ref<EntitySearchField[]>(
  ModelesClassificationFacebook.getAllSearchFieldsMetadata(),
)

const handleUpdateVisibleFields = async (newFields: string[]) => {
  const result = await saveColumnConfig(newFields)
  if (!result.success) {
    console.error('Échec de la sauvegarde de la configuration des colonnes:', result.error)
  }
}

const handleResetVisibleFields = async () => {
  const result = await resetColumnConfig()
  if (!result.success) {
    console.error('Échec du rétablissement des colonnes:', result.error)
  }
}

const onExport = async () => {
  await exportModelesClassificationFacebooksToCsv(modelesClassificationFacebooks.value)
}

onMounted(() => {
  loadColumnConfig()
})
</script>
<style scoped></style>
