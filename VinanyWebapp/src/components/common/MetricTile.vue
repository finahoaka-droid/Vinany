<template>
  <div class="p-3 bg-base-200/50 rounded-lg space-y-1" :class="{ 'text-center': centered }">
    <span class="text-xs font-semibold text-base-content/60 block">{{ label }}</span>
    <div class="flex items-center gap-2" :class="{ 'justify-center': centered }">
      <GenesisIcon v-if="icon" :name="icon" :class="toneTextClass[tone]" />
      <span class="font-bold text-sm" :class="valueClass ?? 'text-base-content'">
        <slot>{{ value }}</slot>
      </span>
    </div>
  </div>
</template>

<script setup lang="ts">
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import { toneTextClass, type Tone } from '@/utils/tone'

withDefaults(
  defineProps<{
    label: string
    value?: string | number
    icon?: string
    tone?: Tone
    valueClass?: string
    centered?: boolean
  }>(),
  { tone: 'primary' },
)
</script>
