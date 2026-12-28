<template>
  <div>
    <PageHero
      pretitle="Données · Liste"
      title="Données encodées"
      subtitle="Les mêmes publications, prêtes pour Weka, avec leurs classes."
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
        :searchFn="searchDonneesFacebookEncodeds"
        :getPaginationData="getPaginationData"
        :listComponent="DonneesFacebookEncodedList"
        :entities="donneesFacebookEncodeds"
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
import { DonneesFacebookEncoded } from '@/models/DonneesFacebookEncodedModel'
import DonneesFacebookEncodedList from '@/entities/donneesFacebookEncoded/DonneesFacebookEncodedList.vue'
import EntityTable from '@/components/table/EntityTable.vue'
import PageHero from '@/components/layout/PageHero.vue'
import PageSheet from '@/components/layout/PageSheet.vue'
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
  layoutMode,
} = useDonneesFacebookEncodeds()

const searchFields = ref<EntitySearchField[]>(DonneesFacebookEncoded.getAllSearchFieldsMetadata())

const handleUpdateVisibleFields = async (newFields: string[]) => {
  const result = await saveColumnConfig(newFields)
  if (!result.success) {
    console.error('Échec de la sauvegarde de la configuration des colonnes:', result.error)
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
