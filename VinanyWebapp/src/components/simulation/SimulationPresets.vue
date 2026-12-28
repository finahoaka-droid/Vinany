<template>
  <!-- Exemples rapides : libellé au-dessus, puis les 4 boutons alignés sur une ligne -->
  <div class="space-y-3">
    <p class="text-small font-semibold text-base-content/75">
      {{ $t('simulation.presets.title') }}
    </p>
    <div class="grid grid-cols-2 gap-2 sm:grid-cols-4">
      <GenesisButton
        v-for="p in presets"
        :key="p.type"
        type="button"
        class="btn-sm btn-outline w-full"
        :icon="p.icon"
        :label="$t('simulation.presets.' + p.type)"
        @click="emit('apply', p.type)"
      />
    </div>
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
