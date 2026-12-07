<template>
  <div class="flex flex-wrap items-center gap-2">
    <span class="text-xs font-semibold text-base-content/60"
      >{{ $t('simulation.presets.title') }} :</span
    >
    <GenesisButton
      v-for="p in presets"
      :key="p.type"
      type="button"
      class="btn-xs btn-outline"
      :icon="p.icon"
      :label="$t('simulation.presets.' + p.type)"
      @click="emit('apply', p.type)"
    />
  </div>
</template>

<script setup lang="ts">
import GenesisButton from '@/components/button/GenesisButton.vue'

export type PresetType = 'photo' | 'video' | 'album' | 'lien'

const presets: { type: PresetType; icon: string }[] = [
  { type: 'photo', icon: 'fas fa-image' },
  { type: 'video', icon: 'fas fa-video' },
  { type: 'album', icon: 'fas fa-images' },
  { type: 'lien', icon: 'fas fa-link' },
]

const emit = defineEmits<{ (e: 'apply', type: PresetType): void }>()
</script>
