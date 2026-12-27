<template>
  <div class="w-full">
    <!-- Header -->
    <div class="mb-6 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
      <h3 class="text-2xl font-bold tracking-tight text-base-content sm:text-3xl">
        {{ $t('entity.nav', { entity: 'DonneesFacebookEncoded' }) }}
        <span class="text-base-content/50 font-normal"> {{ $t('entity.list.nav') }}</span>
      </h3>
      <div class="flex flex-wrap items-center gap-3">
        <!-- Composant réutilisable pour le basculement de vue -->
        <LayoutSwitcher v-model="layoutMode" />

        <!-- <GenesisButton
          title="Create new donneesFacebookEncoded"
          @click="goToCreateFormView"
          class="btn-secondary h-auto min-h-10 w-full whitespace-normal sm:w-auto"
        >
          <PlusIcon />
          {{ $t('button.addEntity', { entity: 'DonneesFacebookEncoded' }) }}
        </GenesisButton> -->
      </div>
    </div>

    <!-- Table -->
    <EntityTable
      :entity-model="{}"
      :entity-search-fields="searchFields"
      :searchFn="searchDonneesFacebookEncodeds"
      :getPaginationData="getPaginationData"
      :listComponent="DonneesFacebookEncodedList"
      :entities="donneesFacebookEncodeds"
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
import { DonneesFacebookEncoded } from '@/models/DonneesFacebookEncodedModel'
import DonneesFacebookEncodedList from '@/entities/donneesFacebookEncoded/DonneesFacebookEncodedList.vue'
import EntityTable from '@/components/table/EntityTable.vue'
import LayoutSwitcher from '@/components/button/LayoutSwitcher.vue'
import { useDonneesFacebookEncodeds } from '@/composables/useDonneesFacebookEncodeds'
import GenesisButton from '@/components/button/GenesisButton.vue'
import PlusIcon from '@/components/icons/PlusIcon.vue'

const {
  donneesFacebookEncodeds,
  searchDonneesFacebookEncodeds,
  message,
  getPaginationData,
  goToCreateFormView,
  exportDonneesFacebookEncodedsToCsv,
  visibleListFields,
  loadColumnConfig,
  saveColumnConfig,
  resetColumnConfig,
  layoutMode,
} = useDonneesFacebookEncodeds()

const searchFields = ref<EntitySearchField[]>(DonneesFacebookEncoded.getAllSearchFieldsMetadata())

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
  await exportDonneesFacebookEncodedsToCsv(donneesFacebookEncodeds.value)
}

onMounted(() => {
  loadColumnConfig()
})
</script>
<style scoped></style>
