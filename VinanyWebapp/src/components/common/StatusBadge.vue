<template>
  <span
    class="badge font-bold gap-1.5"
    :class="[toneBadgeClass[tone], small ? 'badge-sm' : 'py-3 px-3.5']"
  >
    <GenesisIcon v-if="icon" :name="icon" class="text-xs" />
    <slot>{{ label }}</slot>
  </span>
</template>

<script setup lang="ts">
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import { toneBadgeClass, type Tone } from '@/utils/tone'

withDefaults(
  defineProps<{
    label?: string
    tone?: Tone | 'ghost'
    icon?: string
    small?: boolean
  }>(),
  { tone: 'ghost' },
)
</script>
