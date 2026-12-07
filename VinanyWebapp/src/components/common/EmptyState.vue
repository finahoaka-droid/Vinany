<template>
  <div
    class="card bg-base-100 shadow-md border p-8 text-center space-y-4"
    :class="tone === 'primary' && spinning ? 'border-primary/30' : 'border-base-300'"
  >
    <div
      class="w-16 h-16 rounded-full flex items-center justify-center text-3xl mx-auto"
      :class="[toneSoftClass[tone], { 'animate-spin': spinning }]"
    >
      <GenesisIcon :name="icon" />
    </div>
    <h3 class="text-lg font-bold text-base-content">{{ title }}</h3>
    <p class="text-xs text-base-content/70 max-w-md mx-auto leading-relaxed"><slot /></p>
  </div>
</template>

<script setup lang="ts">
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import { toneSoftClass, type Tone } from '@/utils/tone'

withDefaults(
  defineProps<{
    icon: string
    title: string
    tone?: Tone
    spinning?: boolean
  }>(),
  { tone: 'accent' },
)
</script>
