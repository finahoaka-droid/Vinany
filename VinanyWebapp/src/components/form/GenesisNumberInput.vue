<template>
  <GenesisInput
    v-bind="$attrs"
    type="number"
    :label="label"
    :violation="violation"
    :mandatory="mandatory"
    :value="modelValue"
    @update:model-value="onUpdate"
  />
</template>

<script setup lang="ts">
import GenesisInput from '@/components/form/GenesisInput.vue'

defineOptions({ inheritAttrs: false })

defineProps<{
  modelValue: number | undefined
  label?: string
  violation?: string
  mandatory?: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: number): void
}>()

const onUpdate = (value: string | File | null) => {
  const n = Number(value)
  emit('update:modelValue', Number.isNaN(n) ? 0 : n)
}
</script>
