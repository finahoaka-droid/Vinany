<template>
  <tr class="hover:bg-base-200">
    <template v-for="field in DonneesFacebookBrute.getAllSearchFieldsMetadata()" :key="field.key">
      <td
        v-show="field.showInTable && visibleFields.includes(field.key)"
        class="px-3 py-2"
        :class="{
          'sticky left-0 bg-base-200 font-semibold': field.identifier,
        }"
      >
        <template v-if="field.type === 'date'">
          {{ formatDate(donneesFacebookBruteData[field.key]) }}
        </template>

        <template v-else-if="field.type === 'number'">
          {{
            donneesFacebookBruteData[field.key] != null
              ? $n(donneesFacebookBruteData[field.key], 'decimal')
              : '--'
          }}
        </template>

        <template v-else-if="field.type === 'select'">
          {{
            donneesFacebookBruteData[field.key] != null
              ? donneesFacebookBruteData[field.key].getKeyValue()
              : '--'
          }}
        </template>

        <template v-else-if="field.type === 'file'">
          <img
            v-if="donneesFacebookBruteData[field.key]"
            :src="getUrl(donneesFacebookBruteData[field.key])"
            :alt="field.key"
            class="max-h-10 max-w-10"
          />
        </template>

        <template v-else>
          {{ donneesFacebookBruteData[field.key] ?? '--' }}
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
import { DonneesFacebookBrute } from '@/models/DonneesFacebookBruteModel'
import EntityRowActions from '@/components/table/EntityRowActions.vue'
import { useDateFormat } from '@/composables/useDateFormat'

const props = defineProps({
  donneesFacebookBrute: {
    type: Object as PropType<DonneesFacebookBrute>,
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

const donneesFacebookBruteData = computed(() => {
  return props.donneesFacebookBrute as Record<string, any>
})

const emit = defineEmits<{
  (e: 'request-delete', donneesFacebookBrute: DonneesFacebookBrute): void
  (e: 'request-view', donneesFacebookBrute: DonneesFacebookBrute): void
  (e: 'request-update', donneesFacebookBrute: DonneesFacebookBrute): void
}>()

const deleteRow = () => emit('request-delete', props.donneesFacebookBrute)
const viewRow = () => emit('request-view', props.donneesFacebookBrute)
const updateRow = () => emit('request-update', props.donneesFacebookBrute)
const { formatDate } = useDateFormat()
</script>
<style scoped></style>
