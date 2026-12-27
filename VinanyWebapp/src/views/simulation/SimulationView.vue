<template>
  <div class="w-full max-w-6xl mx-auto space-y-8 md:space-y-12">
    <PageHeader
      :title="$t('simulation.title')"
      :subtitle="$t('simulation.subtitle')"
      icon="fas fa-wand-magic-sparkles"
      tone="accent"
    />

    <AlertBanner v-if="erreur" type="error" :title="$t('simulation.errorTitle')" :message="erreur">
      <GenesisButton
        v-if="erreur.includes('entraînement') || erreur.includes('modèle')"
        class="btn-xs btn-primary mt-2"
        icon="fas fa-brain"
        :label="$t('simulation.goTraining')"
        @click="router.push('/entrainement')"
      />
    </AlertBanner>

    <!-- Une seule colonne : formulaire, puis résultats en dessous -->
    <!-- Formulaire -->
    <section>
      <form @submit.prevent="predire" class="space-y-5">
        <VersionsModelesCard
          :par-cible="versions.parCible.value"
          :choix="versions.choix"
          :en-chargement="versions.enChargement.value"
          :echec="versions.echec.value"
          @choisir="(cible, id) => (versions.choix[cible] = id)"
          @recharger="versions.charger"
        />
        <SimulationPresets @apply="appliquerPreset" />
        <SimulationTextCard v-model:form="form" v-model:texte="texteMessage" />
        <div class="grid grid-cols-1 gap-5 lg:grid-cols-2">
          <SimulationMediaCard v-model:form="form" />
          <SimulationPlanningCard v-model:form="form" />
        </div>

        <GenesisButton
          type="submit"
          class="btn-primary w-full shadow-lg sm:w-auto"
          icon="fas fa-wand-magic-sparkles"
          :is-loading="isLoading"
          :label="isLoading ? $t('simulation.predicting') : $t('simulation.predict')"
        />
      </form>
    </section>

    <!-- Résultats -->
    <section class="space-y-4">
      <EmptyState
        v-if="isLoading"
        icon="fas fa-spinner"
        tone="primary"
        spinning
        :title="$t('simulation.loading.title')"
      >
        {{ $t('simulation.loading.text') }}
      </EmptyState>

      <EmptyState
        v-else-if="!resultat"
        icon="fas fa-chart-line"
        :title="$t('simulation.empty.title')"
      >
        {{ $t('simulation.empty.text') }}
      </EmptyState>

      <template v-else>
        <PredictionCard
          :title="$t('simulation.result.reactions')"
          icon="fas fa-heart"
          icon-tone="error"
          tone="primary"
          :detail="resultat.reactions"
          :caption="$t('simulation.result.predictedRange')"
          :value-label="
            formatClasseLabel('reactions_classe', resultat.reactions?.classePredite || '')
          "
          :badge-label="fiabiliteLabel(resultat.reactions)"
          :badge-tone="fiabiliteTone(resultat.reactions)"
          :format-class="(c) => libelleAvecRepere(resultat?.reactions, c)"
        />

        <PredictionCard
          :title="$t('simulation.result.comments')"
          icon="fas fa-comments"
          icon-tone="primary"
          tone="secondary"
          :detail="resultat.commentaires"
          :caption="$t('simulation.result.estimate')"
          :value-label="
            formatClasseLabel('commentaires_classe', resultat.commentaires?.classePredite || '')
          "
          :badge-label="fiabiliteLabel(resultat.commentaires)"
          :badge-tone="fiabiliteTone(resultat.commentaires)"
          :format-class="(c) => libelleAvecRepere(resultat?.commentaires, c)"
        />

        <PredictionCard
          :title="$t('simulation.result.views')"
          icon="fas fa-eye"
          icon-tone="accent"
          tone="accent"
          :detail="resultat.vues"
          :caption="$t('simulation.result.estimate')"
          :value-label="formatClasseLabel('vues_classe', resultat.vues?.classePredite || '')"
          :badge-label="fiabiliteLabel(resultat.vues)"
          :badge-tone="fiabiliteTone(resultat.vues)"
          :show-result="!!resultat.vues?.applicable && resultat.vues.classePredite !== 'inconnue'"
          :format-class="(c) => libelleAvecRepere(resultat?.vues, c)"
        >
          <template #empty>
            <AlertBanner
              type="info"
              :message="resultat.vues?.avertissement || $t('simulation.result.viewsInfo')"
            />
          </template>
        </PredictionCard>
      </template>
    </section>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import PageHeader from '@/components/common/PageHeader.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import SimulationPresets from '@/components/simulation/SimulationPresets.vue'
import SimulationTextCard from '@/components/simulation/SimulationTextCard.vue'
import SimulationMediaCard from '@/components/simulation/SimulationMediaCard.vue'
import SimulationPlanningCard from '@/components/simulation/SimulationPlanningCard.vue'
import VersionsModelesCard from '@/components/simulation/VersionsModelesCard.vue'
import PredictionCard from '@/components/simulation/PredictionCard.vue'
import { useSimulation } from '@/composables/useSimulation'
import type { PredictionDetail } from '@/models/SimulationModel'
import type { Tone } from '@/utils/tone'
import { libelleClasse } from '@/utils/classes'

const router = useRouter()
const { t, te } = useI18n()

const {
  versions,
  isLoading,
  resultat,
  erreur,
  texteMessage,
  form,
  predire,
  appliquerPreset,
  formatClasseLabel,
} = useSimulation()

/** « Élevé (plus de 31 réactions) » : libellé de la classe suivi de son repère chiffré, s'il existe. */
function libelleAvecRepere(detail: PredictionDetail | null | undefined, classe: string): string {
  const repere = detail?.reperes?.[classe]
  return repere ? `${libelleClasse(classe)} (${repere})` : libelleClasse(classe)
}

function fiabiliteLabel(detail: PredictionDetail | null | undefined): string {
  if (detail?.classePredite === 'inconnue') return t('simulation.result.unavailable')
  const f = detail?.fiabilite
  if (!f) return t('simulation.result.notEvaluated')
  return te(`simulation.reliability.${f}`) ? t(`simulation.reliability.${f}`) : f
}

function fiabiliteTone(detail: PredictionDetail | null | undefined): Tone | 'ghost' {
  return detail?.fiabilite === 'FIABLE' ? 'success' : 'warning'
}
</script>
