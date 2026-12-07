<template>
  <div class="p-4">
    <div v-if="!loading && message" class="text-center py-10 text-gray-500">
      {{ message }}
    </div>
    <div v-else class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
      <component
        v-for="donneesFacebookEncoded in data"
        :key="donneesFacebookEncoded.getKeyValue()"
        :is="DonneesFacebookEncodedCard"
        :donneesFacebookEncoded="donneesFacebookEncoded"
        v-bind="itemProps"
        @request-view="$emit('request-view', $event)"
        @request-delete="$emit('request-delete', $event)"
        @request-update="$emit('request-update', $event)"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import DonneesFacebookEncodedCard from './DonneesFacebookEncodedCard.vue'
import { DonneesFacebookEncoded } from '@/models/DonneesFacebookEncodedModel'
import { computed, type PropType } from 'vue'

const props = defineProps({
  data: { type: Array as PropType<DonneesFacebookEncoded[]>, required: true },
  message: String,
  loading: { type: Boolean, default: false },
  viewAction: { type: Boolean, default: true },
  editAction: { type: Boolean, default: true },
  removeAction: { type: Boolean, default: true },
  visibleFields: { type: Array as PropType<string[]>, default: () => [] },
})

defineEmits<{
  (e: 'request-view', donneesFacebookEncoded: DonneesFacebookEncoded): void
  (e: 'request-delete', donneesFacebookEncoded: DonneesFacebookEncoded): void
  (e: 'request-update', donneesFacebookEncoded: DonneesFacebookEncoded): void
}>()

const itemProps = computed(() => ({
  visibleFields: props.visibleFields,
  viewAction: props.viewAction,
  editAction: props.editAction,
  removeAction: props.removeAction,
}))
</script>
<style scoped></style>
