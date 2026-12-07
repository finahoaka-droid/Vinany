<template>
  <div
    class="flex flex-col md:flex-row md:items-center justify-between gap-4 pb-4 border-b border-base-300"
  >
    <div class="flex items-center gap-3">
      <div
        v-if="icon"
        class="w-12 h-12 rounded-xl flex items-center justify-center text-2xl shadow-sm"
        :class="toneSoftClass[tone]"
      >
        <GenesisIcon :name="icon" />
      </div>
      <div>
        <h1 class="text-2xl font-bold text-base-content tracking-tight">{{ title }}</h1>
        <p v-if="subtitle" class="text-sm text-base-content/60">{{ subtitle }}</p>
      </div>
    </div>
    <div v-if="$slots.actions"><slot name="actions" /></div>
  </div>
</template>

<script setup lang="ts">
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import { toneSoftClass, type Tone } from '@/utils/tone'

withDefaults(
  defineProps<{
    title: string
    subtitle?: string
    icon?: string
    tone?: Tone
  }>(),
  { tone: 'primary' },
)
</script>
