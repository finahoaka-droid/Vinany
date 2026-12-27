<template>
  <SectionCard :title="$t('entrainement.running')" icon="fas fa-gear" highlighted>
    <p class="text-xs sm:text-sm text-base-content/70 max-w-2xl">
      {{ $t('entrainement.runningDetail') }}
    </p>
    <p v-if="progression" class="flex justify-between gap-3 text-sm font-semibold">
      <span>{{ progression.message }}</span>
      <span class="font-mono">{{ progression.actuel }}/{{ progression.total }}</span>
    </p>
    <ProgressBar
      :value="progression?.actuel ?? 0"
      :max="progression?.total || 3"
      :indeterminate="!progression?.actuel"
    />
    <p class="text-xs text-base-content/70">{{ $t('entrainement.quitter') }}</p>
  </SectionCard>
</template>

<script setup lang="ts">
import SectionCard from '@/components/common/SectionCard.vue'
import ProgressBar from '@/components/common/ProgressBar.vue'
import type { EntrainementProgression } from '@/models/EntrainementModel'

defineProps<{ progression: EntrainementProgression | null }>()
</script>
