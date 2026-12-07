<template>
  <div class="flex flex-col w-full">
    <label v-if="label" class="label font-medium">{{ label }}</label>
    <div class="flex items-center gap-2">
      <input
        v-bind="$attrs"
        type="range"
        class="range range-xs range-primary flex-1"
        :min="min"
        :max="max"
        :value="modelValue"
        @input="emit('update:modelValue', Number(($event.target as HTMLInputElement).value))"
      />
      <span class="font-mono font-bold text-xs w-10 text-right">{{ modelValue }}{{ unit }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
defineOptions({ inheritAttrs: false })

withDefaults(
  defineProps<{
    modelValue: number
    label?: string
    min?: number
    max?: number
    unit?: string
  }>(),
  { min: 0, max: 100, unit: '' },
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: number): void
}>()
</script>
