<template>
  <div class="w-full">
    <!-- Header -->
    <div class="mb-6 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
      <h3 class="text-2xl font-bold tracking-tight text-base-content sm:text-3xl">
        {{ $t('entity.nav', { entity: 'DonneesFacebookBrute' }) }}
        <span class="text-base-content/50 font-normal"> {{ $t('entity.list.nav') }}</span>
      </h3>
      <div class="flex flex-wrap items-center gap-3">
        <!-- Composant réutilisable pour le basculement de vue -->
        <LayoutSwitcher v-model="layoutMode" />

        <!-- <GenesisButton
          title="Create new donneesFacebookBrute"
          @click="goToCreateFormView"
          class="btn-secondary h-auto min-h-10 w-full whitespace-normal sm:w-auto"
        >
          <PlusIcon />
          {{ $t('button.addEntity', { entity: 'DonneesFacebookBrute' }) }}
        </GenesisButton> -->
      </div>
    </div>

    <!-- Table -->
    <EntityTable
      :entity-model="{}"
      :entity-search-fields="searchFields"
      :searchFn="searchDonneesFacebookBrutes"
      :getPaginationData="getPaginationData"
      :listComponent="DonneesFacebookBruteList"
      :entities="donneesFacebookBrutes"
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
import { DonneesFacebookBrute } from '@/models/DonneesFacebookBruteModel'
import DonneesFacebookBruteList from '@/entities/donneesFacebookBrute/DonneesFacebookBruteList.vue'
import EntityTable from '@/components/table/EntityTable.vue'
import LayoutSwitcher from '@/components/button/LayoutSwitcher.vue'
import { useDonneesFacebookBrutes } from '@/composables/useDonneesFacebookBrutes'
import GenesisButton from '@/components/button/GenesisButton.vue'
import PlusIcon from '@/components/icons/PlusIcon.vue'

const {
  donneesFacebookBrutes,
  searchDonneesFacebookBrutes,
  message,
  getPaginationData,
  goToCreateFormView,
  exportDonneesFacebookBrutesToCsv,
  visibleListFields,
  loadColumnConfig,
  saveColumnConfig,
  resetColumnConfig,
  layoutMode,
} = useDonneesFacebookBrutes()

const searchFields = ref<EntitySearchField[]>(DonneesFacebookBrute.getAllSearchFieldsMetadata())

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
  await exportDonneesFacebookBrutesToCsv(donneesFacebookBrutes.value)
}

onMounted(() => {
  loadColumnConfig()
})
</script>
<style scoped></style>
