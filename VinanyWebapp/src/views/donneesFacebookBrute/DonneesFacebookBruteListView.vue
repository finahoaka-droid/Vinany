<template>
  <div>
    <PageHero
      pretitle="Données · Liste"
      title="Données brutes"
      subtitle="Publications de la page telles qu'elles ont été collectées."
      compact
    >
      <template #aside>
        <div class="flex justify-end">
          <LayoutSwitcher v-model="layoutMode" />
        </div>
      </template>
    </PageHero>

    <PageSheet>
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
        @export:csv="onExport"
      />
    </PageSheet>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import type { EntitySearchField } from '@/models/EntityModel'
import { DonneesFacebookBrute } from '@/models/DonneesFacebookBruteModel'
import DonneesFacebookBruteList from '@/entities/donneesFacebookBrute/DonneesFacebookBruteList.vue'
import EntityTable from '@/components/table/EntityTable.vue'
import PageHero from '@/components/layout/PageHero.vue'
import PageSheet from '@/components/layout/PageSheet.vue'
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
  layoutMode,
} = useDonneesFacebookBrutes()

const searchFields = ref<EntitySearchField[]>(DonneesFacebookBrute.getAllSearchFieldsMetadata())

const handleUpdateVisibleFields = async (newFields: string[]) => {
  const result = await saveColumnConfig(newFields)
  if (!result.success) {
    console.error('Échec de la sauvegarde de la configuration des colonnes:', result.error)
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
