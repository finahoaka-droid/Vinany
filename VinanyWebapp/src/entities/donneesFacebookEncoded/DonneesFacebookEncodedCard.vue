<template>
  <div
    class="card bg-base-100 shadow-md border border-base-300 hover:shadow-lg transition-shadow duration-200"
  >
    <div class="card-body p-4">
      <!-- Titre de la carte -->
      <h2 class="card-title text-base font-bold text-primary mb-2 truncate">
        <span> #{{ donneesFacebookEncodedData['id'] }} - DonneesFacebookEncoded </span>
      </h2>

      <!-- Corps de la carte : affiche UNIQUEMENT les champs visibles -->
      <div class="space-y-1 text-sm flex-1">
        <template
          v-for="field in DonneesFacebookEncoded.getAllSearchFieldsMetadata()"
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
                {{ formatDate(donneesFacebookEncodedData[field.key]) }}
              </template>
              <template v-else-if="field.type === 'number'">
                {{
                  donneesFacebookEncodedData[field.key] != null
                    ? $n(donneesFacebookEncodedData[field.key], 'decimal')
                    : '--'
                }}
              </template>
              <template v-else-if="field.type === 'select'">
                {{
                  donneesFacebookEncodedData[field.key] != null
                    ? donneesFacebookEncodedData[field.key].getKeyValue()
                    : '--'
                }}
              </template>
              <template v-else-if="field.type === 'file'">
                <img
                  v-if="donneesFacebookEncodedData[field.key]"
                  :src="getUrl(donneesFacebookEncodedData[field.key])"
                  :alt="field.key"
                  class="max-h-10 max-w-10"
                />
              </template>
              <template v-else>
                {{ donneesFacebookEncodedData[field.key] ?? '--' }}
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
import { getUrl } from '@/composables/useImage'
import { computed, type PropType } from 'vue'
import { DonneesFacebookEncoded } from '@/models/DonneesFacebookEncodedModel'
import EntityRowActions from '@/components/table/EntityRowActions.vue'
import { useDateFormat } from '@/composables/useDateFormat'

const props = defineProps({
  donneesFacebookEncoded: {
    type: Object as PropType<DonneesFacebookEncoded>,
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

const donneesFacebookEncodedData = computed(() => {
  return props.donneesFacebookEncoded as Record<string, any>
})

const emit = defineEmits<{
  (e: 'request-delete', donneesFacebookEncoded: DonneesFacebookEncoded): void
  (e: 'request-view', donneesFacebookEncoded: DonneesFacebookEncoded): void
  (e: 'request-update', donneesFacebookEncoded: DonneesFacebookEncoded): void
}>()

const deleteRow = () => emit('request-delete', props.donneesFacebookEncoded)
const viewRow = () => emit('request-view', props.donneesFacebookEncoded)
const updateRow = () => emit('request-update', props.donneesFacebookEncoded)
const { formatDate } = useDateFormat()
</script>
<style scoped></style>
