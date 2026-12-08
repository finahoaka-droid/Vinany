<template>
  <div class="stat rounded-2xl border border-base-300 bg-base-100 p-4 sm:p-5">
    <div class="stat-title text-navy-60">{{ title }}</div>
    <div class="stat-value mt-1 text-h3" :class="toneTextClass[tone]">
      {{ value }}
    </div>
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
