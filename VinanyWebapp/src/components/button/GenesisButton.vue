<template>
  <button v-bind="$attrs" class="btn" :disabled="isLoading">
    <span v-if="isLoading" class="loading loading-spinner"></span>
    <slot v-else>
      <GenesisIcon v-if="icon" :name="icon" />
      <span v-if="label">{{ label }}</span>
    </slot>
  </button>
</template>

<script setup lang="ts">
import GenesisIcon from '@/components/icons/GenesisIcon.vue'

defineProps<{
  icon?: string
  label?: string
  isLoading?: boolean
}>()
</script>
