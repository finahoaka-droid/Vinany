<template>
  <div class="stat bg-base-200/60 rounded-xl p-4 border border-base-300">
    <div class="stat-title text-xs font-medium">{{ title }}</div>
    <div class="stat-value text-2xl" :class="toneTextClass[tone]">{{ value }}</div>
    <div v-if="description" class="stat-desc text-xs">{{ description }}</div>
  </div>
</template>

<script setup lang="ts">
import { toneTextClass, type Tone } from '@/utils/tone'

withDefaults(
  defineProps<{
    title: string
    value: string | number
    description?: string
    tone?: Tone
  }>(),
  { tone: 'primary' },
)
</script>
