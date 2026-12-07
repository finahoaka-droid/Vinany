<template>
  <tr class="hover:bg-base-200">
    <template v-for="field in DonneesFacebookEncoded.getAllSearchFieldsMetadata()" :key="field.key">
      <td
        v-show="field.showInTable && visibleFields.includes(field.key)"
        class="px-3 py-2"
        :class="{
          'sticky left-0 bg-base-200 font-semibold': field.identifier,
        }"
      >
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
      </td>
    </template>

    <!-- Actions -->
    <td class="px-3 py-2 bg-base-200 sticky right-0 text-end">
      <div class="rounded-md inline-flex">
        <EntityRowActions
          :view="viewAction"
          :remove="removeAction"
          :edit="editAction"
          @delete-row="deleteRow"
          @view-row="viewRow"
          @edit-row="updateRow"
        />
      </div>
    </td>
  </tr>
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
