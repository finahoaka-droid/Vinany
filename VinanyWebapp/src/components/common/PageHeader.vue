<template>
  <div class="flex flex-col justify-between gap-5 pb-2 md:flex-row md:items-end">
    <div class="flex items-start gap-4">
      <div
        v-if="icon"
        class="cut-tr grid h-12 w-12 shrink-0 place-items-center rounded-2xl text-xl [--cut:12px] md:h-14 md:w-14 md:text-2xl"
        :class="toneSoftClass[tone]"
      >
        <GenesisIcon :name="icon" />
      </div>
      <div class="min-w-0">
        <h1
          class="text-2xl font-bold leading-tight tracking-tight text-base-content sm:text-3xl lg:text-4xl"
        >
          {{ title }}
        </h1>
        <p v-if="subtitle" class="mt-1.5 max-w-2xl text-sm text-base-content/65 sm:text-base">
          {{ subtitle }}
        </p>
      </div>
    </div>
    <div v-if="$slots.actions" class="flex flex-wrap gap-2"><slot name="actions" /></div>
  </div>
</template>

<script setup lang="ts">
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import { toneSoftClass, type Tone } from '@/utils/tone'

withDefaults(
  defineProps<{
    title: string
    subtitle?: string
    icon?: string
    tone?: Tone
  }>(),
  { tone: 'primary' },
)
</script>
