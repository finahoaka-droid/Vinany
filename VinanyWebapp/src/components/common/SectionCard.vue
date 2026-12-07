<template>
  <div
    class="card bg-base-100 shadow-md border transition-all duration-300"
    :class="[borderClass, { 'ring-2 ring-primary shadow-lg': highlighted }]"
  >
    <div class="card-body" :class="compact ? 'p-5 space-y-3' : 'p-6'">
      <div v-if="title || $slots['header-extra']" class="flex items-center justify-between gap-3">
        <div class="flex items-center gap-3">
          <div
            v-if="icon"
            class="w-9 h-9 rounded-lg flex items-center justify-center"
            :class="toneSoftClass[tone]"
          >
            <GenesisIcon :name="icon" />
          </div>
          <div>
            <h2 class="card-title text-base">{{ title }}</h2>
            <p v-if="subtitle" class="text-xs text-base-content/70">{{ subtitle }}</p>
          </div>
        </div>
        <slot name="header-extra" />
      </div>
      <slot />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import { toneSoftClass, type Tone } from '@/utils/tone'

const props = withDefaults(
  defineProps<{
    title?: string
    subtitle?: string
    icon?: string
    tone?: Tone
    highlighted?: boolean
    compact?: boolean
    success?: boolean
  }>(),
  { tone: 'primary' },
)

const borderClass = computed(() => (props.success ? 'border-success/30' : 'border-base-300'))
</script>
