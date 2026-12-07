<template>
  <SectionCard
    :title="$t('collecte.progressTitle')"
    :icon="isEnCours ? 'fas fa-spinner' : 'fas fa-chart-line'"
    :highlighted="isEnCours"
  >
    <template #header-extra>
      <StatusBadge :label="etapeLabel" :tone="etapeTone" small />
    </template>

    <!-- Progression textuelle + pourcentage -->
    <div
      class="p-5 rounded-2xl bg-base-200/70 border border-base-300 flex flex-col md:flex-row md:items-center justify-between gap-4"
    >
      <div>
        <div class="text-3xl font-extrabold text-primary">{{ progressionTexte }}</div>
        <p class="text-xs text-base-content/70 mt-1 flex items-center gap-1.5">
          <GenesisIcon name="fas fa-circle-info" class="text-primary" />
          {{ progression.message || $t('collecte.ready') }}
        </p>
      </div>
      <div class="text-right">
        <span class="text-3xl md:text-4xl font-black text-base-content">{{ pourcentage }}%</span>
        <span class="text-xs text-base-content/60 font-medium block">
          {{ $t('collecte.completed') }}
        </span>
      </div>
    </div>

    <ProgressBar :value="pourcentage" :indeterminate="isEnCours && pourcentage === 0" />

    <!-- Étapes du pipeline -->
    <div class="flex flex-wrap gap-2">
      <span
        v-for="step in steps"
        :key="step"
        class="px-2.5 py-1 rounded-lg border text-xs"
        :class="getStepClass(step)"
      >
        {{ $t('collecte.steps.' + step) }}
      </span>
    </div>

    <div v-if="!isEnCours && progression.actuel > 0" class="flex justify-end">
      <GenesisButton
        class="btn-ghost btn-xs text-base-content/60"
        icon="fas fa-eraser"
        :label="$t('collecte.resetDisplay')"
        @click="emit('reset')"
      />
    </div>
  </SectionCard>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import SectionCard from '@/components/common/SectionCard.vue'
import StatusBadge from '@/components/common/StatusBadge.vue'
import ProgressBar from '@/components/common/ProgressBar.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import type { CollecteProgression } from '@/models/CollecteModel'
import type { Tone } from '@/utils/tone'

const props = defineProps<{
  progression: CollecteProgression
  progressionTexte: string
  pourcentage: number
  isEnCours: boolean
}>()

const emit = defineEmits<{ (e: 'reset'): void }>()

const { t, te } = useI18n()

const steps = ['RECUPERATION_POSTS', 'TRAITEMENT_POSTS', 'ENCODAGE', 'SAUVEGARDE', 'GENERATION_CSV']
const stepsOrder = [...steps, 'TERMINE']

const etapeLabel = computed(() => {
  const key = `collecte.steps.${props.progression.etape}`
  return te(key) ? t(key) : props.progression.etape || t('collecte.steps.EN_COURS')
})

const etapeTone = computed<Tone | 'ghost'>(() => {
  if (props.progression.etape === 'TERMINE') return 'success'
  if (props.progression.etape === 'ERREUR') return 'error'
  if (props.isEnCours) return 'primary'
  return 'ghost'
})

function getStepClass(stepName: string): string {
  const courante = props.progression.etape
  if (courante === 'TERMINE') return 'bg-success/10 border-success/30 text-success'
  if (courante === stepName) {
    return 'bg-primary/10 border-primary text-primary font-bold shadow-sm animate-pulse'
  }
  if (stepsOrder.indexOf(courante) > stepsOrder.indexOf(stepName)) {
    return 'bg-success/5 border-success/20 text-success'
  }
  return 'bg-base-200/50 border-base-300 text-base-content/50'
}
</script>
