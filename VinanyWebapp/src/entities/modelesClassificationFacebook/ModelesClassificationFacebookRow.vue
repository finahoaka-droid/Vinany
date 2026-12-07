<template>
  <tr class="hover:bg-base-200">
    <template
      v-for="field in ModelesClassificationFacebook.getAllSearchFieldsMetadata()"
      :key="field.key"
    >
      <td
        v-show="field.showInTable && visibleFields.includes(field.key)"
        class="px-3 py-2"
        :class="{
          'sticky left-0 bg-base-200 font-semibold': field.identifier,
        }"
      >
        <template v-if="field.type === 'date' || field.type === 'datetime-local'">
          {{ formatDate(modelesClassificationFacebookData[field.key]) }}
        </template>

        <template v-else-if="field.type === 'number'">
          {{
            modelesClassificationFacebookData[field.key] != null
              ? $n(modelesClassificationFacebookData[field.key], 'decimal')
              : '--'
          }}
        </template>

        <template v-else-if="field.type === 'select'">
          {{
            modelesClassificationFacebookData[field.key] != null
              ? modelesClassificationFacebookData[field.key].getKeyValue()
              : '--'
          }}
        </template>

        <template v-else-if="field.type === 'file'">
          <img
            v-if="modelesClassificationFacebookData[field.key]"
            :src="getUrl(modelesClassificationFacebookData[field.key])"
            :alt="field.key"
            class="max-h-10 max-w-10"
          />
        </template>

        <template v-else>
          {{ modelesClassificationFacebookData[field.key] ?? '--' }}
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
import { computed, type PropType } from 'vue'
import { ModelesClassificationFacebook } from '@/models/ModelesClassificationFacebookModel'
import EntityRowActions from '@/components/table/EntityRowActions.vue'
import { useDateFormat } from '@/composables/useDateFormat'
import { getUrl } from '@/composables/useImage'

const props = defineProps({
  modelesClassificationFacebook: {
    type: Object as PropType<ModelesClassificationFacebook>,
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

const modelesClassificationFacebookData = computed(() => {
  return props.modelesClassificationFacebook as Record<string, any>
})

const emit = defineEmits<{
  (e: 'request-delete', modelesClassificationFacebook: ModelesClassificationFacebook): void
  (e: 'request-view', modelesClassificationFacebook: ModelesClassificationFacebook): void
  (e: 'request-update', modelesClassificationFacebook: ModelesClassificationFacebook): void
}>()

const deleteRow = () => emit('request-delete', props.modelesClassificationFacebook)
const viewRow = () => emit('request-view', props.modelesClassificationFacebook)
const updateRow = () => emit('request-update', props.modelesClassificationFacebook)
const { formatDate } = useDateFormat()
</script>
<style scoped></style>
