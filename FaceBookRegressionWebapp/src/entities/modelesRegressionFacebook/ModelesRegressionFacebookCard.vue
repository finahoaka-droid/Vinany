<template>
  <div
    class="card bg-base-100 shadow-md border border-base-300 hover:shadow-lg transition-shadow duration-200"
  >
    <div class="card-body p-4">
      <!-- Titre de la carte -->
      <h2 class="card-title text-base font-bold text-primary mb-2 truncate">
        <span> #{{ modelesRegressionFacebookData['id'] }} - ModelesRegressionFacebook </span>
      </h2>

      <!-- Corps de la carte : affiche UNIQUEMENT les champs visibles -->
      <div class="space-y-1 text-sm flex-1">
        <template
          v-for="field in ModelesRegressionFacebook.getAllSearchFieldsMetadata()"
          :key="field.key"
        >
          <div
            v-if="field.showInTable && visibleFields.includes(field.key)"
            class="flex justify-between gap-2 border-b border-base-200 py-1 last:border-0"
          >
            <span class="font-semibold text-base-content/70 text-xs uppercase tracking-wide">
              {{ field.label }}
            </span>
            <span class="text-right text-base-content truncate max-w-[60%]">
              <template v-if="field.type === 'date'">
                {{ formatDate(modelesRegressionFacebookData[field.key]) }}
              </template>
              <template v-else-if="field.type === 'number'">
                {{
                  modelesRegressionFacebookData[field.key] != null
                    ? $n(modelesRegressionFacebookData[field.key], 'decimal')
                    : '--'
                }}
              </template>
              <template v-else-if="field.type === 'select'">
                {{
                  modelesRegressionFacebookData[field.key] != null
                    ? modelesRegressionFacebookData[field.key].getKeyValue()
                    : '--'
                }}
              </template>
              <template v-else-if="field.type === 'file'">
                <img
                  v-if="modelesRegressionFacebookData[field.key]"
                  :src="getUrl(modelesRegressionFacebookData[field.key])"
                  :alt="field.key"
                  class="max-h-10 max-w-10"
                />
              </template>
              <template v-else>
                {{ modelesRegressionFacebookData[field.key] ?? '--' }}
              </template>
            </span>
          </div>
        </template>
      </div>

      <!-- Actions en bas de carte -->
      <div class="card-actions justify-end mt-3 pt-2 border-t border-base-200">
        <EntityRowActions
          :view="viewAction"
          :remove="removeAction"
          :edit="editAction"
          @delete-row="deleteRow"
          @view-row="viewRow"
          @edit-row="updateRow"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, type PropType } from 'vue'
import { ModelesRegressionFacebook } from '@/models/ModelesRegressionFacebookModel'
import EntityRowActions from '@/components/table/EntityRowActions.vue'
import { useDateFormat } from '@/composables/useDateFormat'
import { getUrl } from '@/composables/useImage'

const props = defineProps({
  modelesRegressionFacebook: {
    type: Object as PropType<ModelesRegressionFacebook>,
    required: true,
  },
  viewAction: {
    type: Boolean,
    default: true,
  },
  editAction: {
    type: Boolean,
    default: true,
  },
  removeAction: {
    type: Boolean,
    default: true,
  },
  visibleFields: {
    type: Array as PropType<string[]>,
    default: () => [],
  },
})

const modelesRegressionFacebookData = computed(() => {
  return props.modelesRegressionFacebook as Record<string, any>
})

const emit = defineEmits<{
  (e: 'request-delete', modelesRegressionFacebook: ModelesRegressionFacebook): void
  (e: 'request-view', modelesRegressionFacebook: ModelesRegressionFacebook): void
  (e: 'request-update', modelesRegressionFacebook: ModelesRegressionFacebook): void
}>()

const deleteRow = () => emit('request-delete', props.modelesRegressionFacebook)
const viewRow = () => emit('request-view', props.modelesRegressionFacebook)
const updateRow = () => emit('request-update', props.modelesRegressionFacebook)
const { formatDate } = useDateFormat()
</script>
<style scoped></style>
