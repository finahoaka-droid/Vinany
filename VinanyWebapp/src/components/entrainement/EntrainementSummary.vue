<template>
  <SectionCard>
    <span class="text-xs font-semibold uppercase tracking-wider text-base-content/60">
      {{ $t('entrainement.pipelineStatus') }}
    </span>
    <h2 class="text-xl font-bold text-base-content flex items-center gap-2">
      <GenesisIcon
        :name="partiel ? 'fas fa-triangle-exclamation' : 'fas fa-circle-check'"
        :class="partiel ? 'text-warning' : 'text-success'"
      />
      {{ resultat.message || $t('entrainement.done') }}
    </h2>
    <p v-if="resultat.nbPublications" class="text-sm text-base-content/70">
      {{ volume }}
    </p>
    <AlertBanner v-if="partiel" type="warning" :message="$t('entrainement.partiel')" />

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
import { useI18n } from 'vue-i18n'
import SectionCard from '@/components/common/SectionCard.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import StatCard from '@/components/common/StatCard.vue'
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import type { EntrainementResultat } from '@/models/EntrainementModel'

const props = defineProps<{ resultat: EntrainementResultat }>()
const { t } = useI18n()
const cibles = computed(() => props.resultat.cibles ?? [])
const partiel = computed(() => cibles.value.some((c) => !c.stocke))

const volume = computed(() => {
  const { nbPublications, premierePublication, dernierePublication } = props.resultat
  const n = (nbPublications ?? 0).toLocaleString('fr-FR')
  return premierePublication && dernierePublication
    ? t('entrainement.volumePeriode', {
        n,
        debut: jour(premierePublication),
        fin: jour(dernierePublication),
      })
    : t('entrainement.publications', { n })
})

/** Date sans heure, lue telle quelle : pas de décalage de fuseau. */
function jour(date: string): string {
  return date.split('-').reverse().join('/')
}
</script>
