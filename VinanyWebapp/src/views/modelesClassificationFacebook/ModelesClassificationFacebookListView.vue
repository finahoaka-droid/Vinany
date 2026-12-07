<template>
  <div class="w-full">
    <!-- Header -->
    <div class="flex items-center justify-between mb-6">
      <h3 class="text-xl font-semibold text-base-content">
        {{ $t('entity.nav', { entity: 'ModelesClassificationFacebook' }) }}
        <span class="text-base-content/50 font-normal"> {{ $t('entity.list.nav') }}</span>
      </h3>
      <div class="flex items-center gap-3">
        <!-- Composant réutilisable pour le basculement de vue -->
        <LayoutSwitcher v-model="layoutMode" />

        <GenesisButton
          title="Create new modelesClassificationFacebook"
          @click="goToCreateFormView"
          class="btn-secondary"
        >
          <PlusIcon />
          {{ $t('button.addEntity', { entity: 'ModelesClassificationFacebook' }) }}
        </GenesisButton>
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
