<template>
  <SectionCard :title="label" :icon="icon" :tone="tone">
    <template #header-extra>
      <StatusBadge :label="verdictLabel" :tone="verdictTone" :icon="verdictIcon" />
    </template>

    <div class="grid grid-cols-1 md:grid-cols-12 gap-6 pt-2">
      <!-- Modèle et volume -->
      <div class="md:col-span-5 space-y-3">
        <MetricTile
          :label="$t('entrainement.algorithm')"
          :value="cible.modele || $t('entrainement.none')"
          icon="fas fa-robot"
        />
        <MetricTile
          :label="$t('entrainement.volume')"
          :value="
            cible.nbInstances !== null
              ? $t('entrainement.publications', { n: cible.nbInstances })
              : $t('entrainement.notAvailable')
          "
          icon="fas fa-database"
          tone="secondary"
        />
        <div class="flex items-center gap-2 text-xs">
          <StatusBadge
            small
            :tone="cible.stocke ? 'success' : 'ghost'"
            :label="cible.stocke ? $t('entrainement.storedYes') : $t('entrainement.storedNo')"
          />
          <span
            v-if="cible.nomModeleDb"
            class="font-mono text-base-content/70 truncate"
            :title="cible.nomModeleDb"
          >
            {{ cible.nomModeleDb }}
          </span>
        </div>
      </div>

      <!-- Accuracy vs baseline -->
      <div class="md:col-span-7 space-y-3">
        <template v-if="cible.accuracy !== null && cible.baseline !== null">
          <ProgressBar
            :value="cible.accuracy"
            :label="$t('entrainement.accuracy')"
            :value-label="`${cible.accuracy.toFixed(1)}%`"
            icon="fas fa-bullseye"
          />
          <ProgressBar
            :value="cible.baseline"
            tone="neutral"
            muted
            thin
            :label="$t('entrainement.baseline')"
            :value-label="`${cible.baseline.toFixed(1)}%`"
            icon="fas fa-chart-column"
          />
          <div class="flex items-center justify-between p-3 rounded-lg bg-base-200/70 text-xs">
            <span class="font-semibold text-base-content/70">{{ $t('entrainement.gain') }} :</span>
            <span
              class="font-bold text-sm font-mono flex items-center gap-1"
              :class="gain > 0 ? 'text-success' : 'text-warning'"
            >
              <GenesisIcon :name="gain > 0 ? 'fas fa-arrow-up' : 'fas fa-arrow-down'" />
              {{ (gain > 0 ? '+' : '') + gain.toFixed(1) }}%
            </span>
          </div>
          <div
            v-if="cible.erreursGraves != null"
            class="flex items-center justify-between p-3 rounded-lg bg-base-200/70 text-xs"
          >
            <span class="font-semibold text-base-content/70">
              {{ $t('entrainement.gravesErrors') }} :
            </span>
            <span class="font-bold text-sm font-mono">{{ cible.erreursGraves.toFixed(1) }} %</span>
          </div>
          <div
            v-if="cible.nbTestFinal && cible.accuracyTestFinal != null"
            class="p-3 rounded-lg bg-base-200/70 text-xs space-y-1"
          >
            <span class="font-semibold text-base-content/70 block">
              {{ $t('entrainement.finalTest', { n: cible.nbTestFinal }) }}
            </span>
            <span class="font-mono">
              {{
                $t('entrainement.finalTestResult', {
                  accuracy: cible.accuracyTestFinal.toFixed(1),
                  baseline: (cible.baselineTestFinal ?? 0).toFixed(1),
                })
              }}
            </span>
            <span v-if="cible.margeTestFinal != null" class="block text-base-content/70">
              {{ $t('entrainement.finalTestMargin', { marge: cible.margeTestFinal.toFixed(1) }) }}
            </span>
          </div>
        </template>
        <AlertBanner v-else type="info" :message="$t('entrainement.noAccuracy')" />
      </div>
    </div>

    <!-- Ce que contient chaque classe de ce modèle -->
    <div v-if="classes.length" class="pt-2 border-t border-base-200 space-y-1">
      <span class="text-xs font-semibold text-base-content/70 block">{{
        $t('entrainement.classesTitle')
      }}</span>
      <ul class="text-xs space-y-1">
        <li v-for="[classe, description] in classes" :key="classe">
          <span class="font-semibold">{{ libelleClasse(classe) }}</span> : {{ description }}
        </li>
      </ul>
    </div>

    <!-- Rapport Weka détaillé -->
    <div v-if="cible.resume" class="pt-2 border-t border-base-200">
      <GenesisButton
        class="btn-ghost btn-xs"
        :icon="expanded ? 'fas fa-chevron-up' : 'fas fa-chevron-down'"
        :label="expanded ? $t('entrainement.hideReport') : $t('entrainement.showReport')"
        @click="emit('toggle')"
      />
      <pre
        v-if="expanded"
        class="mt-2 p-3 bg-base-200/60 rounded-lg text-xs font-mono overflow-x-auto whitespace-pre-wrap"
        >{{ cible.resume }}</pre
      >
    </div>
  </SectionCard>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import SectionCard from '@/components/common/SectionCard.vue'
import StatusBadge from '@/components/common/StatusBadge.vue'
import ProgressBar from '@/components/common/ProgressBar.vue'
import MetricTile from '@/components/common/MetricTile.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import type { CibleResultat } from '@/models/EntrainementModel'
import type { Tone } from '@/utils/tone'
import { libelleClasse, ordonnerClasses } from '@/utils/classes'

const props = defineProps<{
  cible: CibleResultat
  label: string
  description: string
  icon: string
  tone: Tone
  verdictLabel: string
  verdictTone: Tone
  verdictIcon: string
  expanded: boolean
}>()

const emit = defineEmits<{ (e: 'toggle'): void }>()

/** Classes de ce modèle avec leur tranche, dans l'ordre faible, moyen, élevé. */
const classes = computed<[string, string][]>(() => {
  const d = props.cible.descriptionsClasses ?? {}
  return ordonnerClasses(Object.keys(d)).map((c) => [c, d[c] as string])
})

const gain = computed(() => (props.cible.accuracy ?? 0) - (props.cible.baseline ?? 0))
</script>
