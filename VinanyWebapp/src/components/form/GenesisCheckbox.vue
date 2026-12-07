<template>
  <label class="flex items-center gap-2 cursor-pointer">
    <input
      v-bind="$attrs"
      type="checkbox"
      class="checkbox checkbox-xs checkbox-primary"
      :checked="modelValue"
      @change="emit('update:modelValue', ($event.target as HTMLInputElement).checked)"
    />
    <span class="text-xs">{{ label }}</span>
  </label>
</template>

<script setup lang="ts">
defineOptions({ inheritAttrs: false })

defineProps<{
  modelValue: boolean
  label: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
}>()
</script>
