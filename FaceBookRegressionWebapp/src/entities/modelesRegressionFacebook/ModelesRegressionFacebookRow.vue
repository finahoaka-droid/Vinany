<template>
  <tr class="hover:bg-base-200">
    <template
      v-for="field in ModelesRegressionFacebook.getAllSearchFieldsMetadata()"
      :key="field.key"
    >
      <td
        v-show="field.showInTable && visibleFields.includes(field.key)"
        class="px-3 py-2"
        :class="{
          'sticky left-0 bg-base-200 font-semibold': field.identifier,
        }"
      >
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
