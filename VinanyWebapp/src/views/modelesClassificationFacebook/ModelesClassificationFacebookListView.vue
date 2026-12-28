<template>
  <div>
    <PageHero
      pretitle="Données · Liste"
      title="Modèles"
      subtitle="Modèles Weka stockés en base : algorithme, cible et exactitude."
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
        :searchFn="searchModelesClassificationFacebooks"
        :getPaginationData="getPaginationData"
        :listComponent="ModelesClassificationFacebookList"
        :entities="modelesClassificationFacebooks"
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
import { ModelesClassificationFacebook } from '@/models/ModelesClassificationFacebookModel'
import ModelesClassificationFacebookList from '@/entities/modelesClassificationFacebook/ModelesClassificationFacebookList.vue'
import EntityTable from '@/components/table/EntityTable.vue'
import PageHero from '@/components/layout/PageHero.vue'
import PageSheet from '@/components/layout/PageSheet.vue'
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

const onExport = async () => {
  await exportModelesClassificationFacebooksToCsv(modelesClassificationFacebooks.value)
}

onMounted(() => {
  loadColumnConfig()
})
</script>
<style scoped></style>
