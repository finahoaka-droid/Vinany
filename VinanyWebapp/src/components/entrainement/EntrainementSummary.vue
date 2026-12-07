<template>
  <SectionCard>
    <span class="text-xs font-semibold uppercase tracking-wider text-base-content/60">
      {{ $t('entrainement.pipelineStatus') }}
    </span>
    <h2 class="text-xl font-bold text-base-content flex items-center gap-2">
      <GenesisIcon name="fas fa-circle-check" class="text-success" />
      {{ resultat.message || $t('entrainement.done') }}
    </h2>

    <div class="grid grid-cols-1 sm:grid-cols-3 gap-4 mt-2">
      <StatCard
        :title="$t('entrainement.stats.targets')"
        :value="cibles.length"
        :description="$t('entrainement.stats.targetsDesc')"
      />
      <StatCard
        :title="$t('entrainement.stats.reliable')"
        :value="cibles.filter((c) => c.verdict === 'FIABLE').length"
        :description="$t('entrainement.stats.reliableDesc')"
        tone="success"
      />
      <StatCard
        :title="$t('entrainement.stats.stored')"
        :value="cibles.filter((c) => c.stocke).length"
        :description="$t('entrainement.stats.storedDesc')"
        tone="secondary"
      />
    </div>
  </SectionCard>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import SectionCard from '@/components/common/SectionCard.vue'
import StatCard from '@/components/common/StatCard.vue'
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import type { EntrainementResultat } from '@/models/EntrainementModel'

const props = defineProps<{ resultat: EntrainementResultat }>()
const cibles = computed(() => props.resultat.cibles ?? [])
</script>
