<template>
  <div class="stat rounded-2xl border border-base-300 bg-base-100 p-4 sm:p-5">
    <div class="stat-title eyebrow text-[0.6875rem] text-base-content/55">{{ title }}</div>
    <div
      class="stat-value mt-1 text-2xl font-bold tracking-tight sm:text-3xl"
      :class="toneTextClass[tone]"
    >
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
