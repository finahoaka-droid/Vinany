<template>
  <GenesisPopup :visible="visible" @close="close">
    <div class="flex flex-col items-center text-center p-4 gap-3">
      <GenesisIcon name="fas fa-triangle-exclamation" class="text-error text-6xl" />
      <div>
        <h5 class="text-lg font-semibold text-error">{{ title }}</h5>
        <p class="mb-1">{{ message }}</p>
        <small v-if="subMessage" class="text-base-content/60">{{ subMessage }}</small>
      </div>
      <GenesisButton @click="close" class="btn-error mt-2" label="Close" />
    </div>
  </GenesisPopup>
</template>

<script setup lang="ts">
import GenesisPopup from '@/components/popup/GenesisPopup.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import GenesisIcon from '@/components/icons/GenesisIcon.vue'

// Props
defineProps<{
  visible: boolean
  title?: string
  message?: string
  subMessage?: string
}>()

// Emit
const emit = defineEmits<{
  (e: 'close', value: boolean): void
}>()

// Methods
const close = () => emit('close', false)
</script>
