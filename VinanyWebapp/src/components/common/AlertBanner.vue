<template>
  <div
    class="alert flex flex-col items-start gap-3 sm:flex-row sm:items-center"
    :class="alertClass[type]"
    role="alert"
  >
    <GenesisIcon :name="iconName[type]" class="text-xl" />
    <div class="flex-1">
      <h3 v-if="title" class="font-bold">{{ title }}</h3>
      <p v-if="message" class="text-sm">{{ message }}</p>
      <slot />
    </div>
    <div v-if="$slots.actions" class="flex items-center gap-2"><slot name="actions" /></div>
  </div>
</template>

<script setup lang="ts">
import GenesisIcon from '@/components/icons/GenesisIcon.vue'

withDefaults(
  defineProps<{
    type?: 'error' | 'warning' | 'info' | 'success'
    title?: string
    message?: string | null
  }>(),
  { type: 'info' },
)

const alertClass = {
  error: 'alert-error',
  warning: 'alert-warning',
  info: 'alert-info',
  success: 'alert-success',
}
const iconName = {
  error: 'fas fa-triangle-exclamation',
  warning: 'fas fa-circle-info',
  info: 'fas fa-circle-info',
  success: 'fas fa-circle-check',
}
</script>
