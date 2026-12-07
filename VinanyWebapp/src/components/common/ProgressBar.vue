<template>
  <div class="space-y-1">
    <div v-if="label || valueLabel" class="flex justify-between text-xs">
      <span class="flex items-center gap-1.5" :class="labelClass">
        <GenesisIcon v-if="icon" :name="icon" />
        {{ label }}
      </span>
      <span class="font-mono font-bold" :class="labelClass">{{ valueLabel }}</span>
    </div>
    <progress
      class="progress w-full rounded-full"
      :class="[toneProgressClass[tone], thin ? 'h-2' : 'h-3', { 'opacity-40': muted }]"
      :value="indeterminate ? undefined : value"
      :max="max"
    ></progress>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import { toneProgressClass, toneTextClass, type Tone } from '@/utils/tone'

const props = withDefaults(
  defineProps<{
    value?: number
    max?: number
    tone?: Tone
    label?: string
    valueLabel?: string
    icon?: string
    thin?: boolean
    muted?: boolean
    indeterminate?: boolean
  }>(),
  { max: 100, tone: 'primary', value: 0 },
)

const labelClass = computed(() =>
  props.muted ? 'text-base-content/70' : [toneTextClass[props.tone], 'font-semibold'],
)
</script>
