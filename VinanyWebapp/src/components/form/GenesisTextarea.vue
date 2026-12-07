<template>
  <div class="flex flex-col w-full">
    <div v-if="label || hint" class="flex items-center justify-between">
      <label :for="areaId" class="label font-medium">{{ label }}</label>
      <span v-if="hint" class="text-xs text-base-content/60">{{ hint }}</span>
    </div>
    <textarea
      v-bind="$attrs"
      :id="areaId"
      class="textarea w-full bg-transparent leading-relaxed"
      :class="{ 'border-error': violation }"
      :value="modelValue"
      @input="emit('update:modelValue', ($event.target as HTMLTextAreaElement).value)"
    ></textarea>
    <ErrorMessage v-if="violation" :message="violation" />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import ErrorMessage from '@/components/common/ErrorMessage.vue'

defineOptions({ inheritAttrs: false })

const props = defineProps<{
  modelValue: string
  label?: string
  hint?: string
  violation?: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
}>()

const areaId = computed(() =>
  props.label
    ? 'area-' + props.label.replace(/\s+/g, '-').toLowerCase()
    : 'area-' + Math.random().toString(36).substring(2, 8),
)
</script>
