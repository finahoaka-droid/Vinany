<template>
  <div
    class="space-y-1 rounded-xl border border-base-300/70 bg-base-200/60 p-3"
    :class="{ 'text-center': centered }"
  >
    <span class="block text-xs font-semibold text-base-content/55">{{ label }}</span>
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
