<template>
  <div
    class="card border bg-base-100 transition-all duration-300"
    :class="[borderClass, { 'border-primary ring-2 ring-primary/25': highlighted }]"
  >
    <div class="card-body" :class="compact ? 'space-y-3 p-4 sm:p-5' : 'gap-4 p-5 sm:p-6'">
      <div
        v-if="title || $slots['header-extra']"
        class="flex flex-wrap items-center justify-between gap-3"
      >
        <div class="flex items-center gap-3">
          <div
            v-if="icon"
            class="grid h-10 w-10 shrink-0 place-items-center rounded-xl"
            :class="toneSoftClass[tone]"
          >
            <GenesisIcon :name="icon" />
          </div>
          <div>
            <h2 class="card-title text-base font-bold leading-tight sm:text-lg">{{ title }}</h2>
            <p v-if="subtitle" class="text-xs text-base-content/60 sm:text-sm">{{ subtitle }}</p>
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
