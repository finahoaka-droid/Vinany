<template>
  <SectionCard :title="title" :icon="icon" :tone="iconTone" compact>
    <template #header-extra>
      <StatusBadge small :tone="badgeTone" :label="badgeLabel" />
    </template>

    <template v-if="showResult && detail">
      <div
        class="p-4 rounded-xl bg-base-200/60 border border-base-300 flex items-center justify-between"
      >
        <div>
          <span class="text-xs text-base-content/60 block">{{ caption }} :</span>
          <span class="text-2xl font-black" :class="toneTextClass[tone]">{{ valueLabel }}</span>
          <span v-if="repereClasse" class="text-xs text-base-content/60 block mt-1">{{
            repereClasse
          }}</span>
        </div>
        <div class="text-right">
          <span class="text-xs text-base-content/60 block"
            >{{ $t('simulation.result.confidence') }} :</span
          >
          <span class="text-2xl font-black text-base-content">
            {{ detail.probabilite?.toFixed(1) }}%
          </span>
        </div>
      </div>

      <div v-if="formatClass && detail.probabilitesParClasse" class="space-y-2">
        <span class="text-xs font-semibold text-base-content/70 block">
          {{ $t('simulation.result.distribution') }} :
        </span>
        <ProgressBar
          v-for="(proba, classe) in detail.probabilitesParClasse"
          :key="classe"
          thin
          :tone="classe === detail.classePredite ? tone : 'neutral'"
          :muted="classe !== detail.classePredite"
          :value="proba"
          :label="formatClass(String(classe))"
          :value-label="`${proba}%`"
        />
      </div>

      <AlertBanner v-if="avertissement" type="warning" :message="avertissement" />
      <p v-if="detail.modele" class="text-xs text-base-content/70">
        {{ $t('versions.utilisee', { id: detail.modele.id, resume: resume(detail.modele) }) }}
      </p>
    </template>

    <slot v-else name="empty" />
  </SectionCard>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import SectionCard from '@/components/common/SectionCard.vue'
import StatusBadge from '@/components/common/StatusBadge.vue'
import ProgressBar from '@/components/common/ProgressBar.vue'
import { useLibelleVersion } from '@/composables/useLibelleVersion'
import { toneTextClass, type Tone } from '@/utils/tone'
import type { PredictionDetail } from '@/models/SimulationModel'

const props = withDefaults(
  defineProps<{
    title: string
    icon: string
    iconTone: Tone
    tone: Tone
    detail: PredictionDetail | null | undefined
    caption: string
    valueLabel: string
    badgeLabel: string
    badgeTone: Tone | 'ghost'
    showResult?: boolean
    /** Si fourni, affiche la distribution des probabilités avec ces libellés */
    formatClass?: (classe: string) => string
  }>(),
  { showResult: true },
)

const { resume } = useLibelleVersion()

/** Toujours affiché, même avec une probabilité élevée. */
const avertissement = computed(() =>
  (props.detail?.avertissement ?? '').replace(/^\[!\]\s*/, '').trim(),
)

/** Repère chiffré de la classe prédite (ex. « plus de 31 réactions »), s'il est fourni par le serveur. */
const repereClasse = computed(() => {
  const d = props.detail
  return d?.reperes?.[d.classePredite] ?? ''
})
</script>
