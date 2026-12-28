<template>
  <div>
    <FormHero
      pretitle="Étape 03 · Prédiction"
      title="Testez avant"
      highlight="de publier."
      subtitle="Décrivez un brouillon, Vinany estime son impact."
      :infos="infos"
      align-top
    >
      <form @submit.prevent="predire">
        <section id="sim-contenu">
          <SimulationTextCard v-model:form="form" v-model:texte="texteMessage" />
        </section>
        <section id="sim-media"><SimulationMediaCard v-model:form="form" /></section>
        <section id="sim-planning"><SimulationPlanningCard v-model:form="form" /></section>
        <div class="mt-10 flex justify-end">
          <GenesisButton
            type="submit"
            class="btn-primary"
            icon="fas fa-wand-magic-sparkles"
            :is-loading="isLoading"
            :label="isLoading ? $t('simulation.predicting') : $t('simulation.predict')"
          />
        </div>
      </form>

      <template #side>
        <!-- Exemples rapides : photo, vidéo, album, lien -->
        <SimulationPresets @apply="appliquerPreset" />
      </template>
    </FormHero>

    <PageSheet
      title="Impact"
      accent="estimé."
      subtitle="Selon les derniers modèles entraînés sur votre page."
    >
      <div class="space-y-6">
        <AlertBanner
          v-if="erreur"
          type="error"
          :title="$t('simulation.errorTitle')"
          :message="erreur"
        >
          <GenesisButton
            v-if="erreur.includes('entraînement') || erreur.includes('modèle')"
            class="btn-xs btn-primary mt-2"
            icon="fas fa-brain"
            :label="$t('simulation.goTraining')"
            @click="router.push('/entrainement')"
          />
        </AlertBanner>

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
          <AlertBanner
            v-if="resultat.avertissementNiveau"
            type="warning"
            :message="resultat.avertissementNiveau"
          />

          <div class="grid items-start gap-6 lg:grid-cols-3">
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
              :badge-label="
                resultat.vues?.applicable
                  ? fiabiliteLabel(resultat.vues)
                  : $t('simulation.result.notApplicable')
              "
              :badge-tone="resultat.vues?.applicable ? fiabiliteTone(resultat.vues) : 'ghost'"
              :show-result="!!resultat.vues?.applicable"
              :format-class="(c) => libelleAvecRepere(resultat?.vues, c)"
            >
              <template #empty>
                <AlertBanner type="info" :message="$t('simulation.result.viewsInfo')" />
              </template>
            </PredictionCard>
          </div>
        </template>
      </div>
    </PageSheet>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import FormHero from '@/components/layout/FormHero.vue'
import PageSheet from '@/components/layout/PageSheet.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import SimulationPresets from '@/components/simulation/SimulationPresets.vue'
import SimulationTextCard from '@/components/simulation/SimulationTextCard.vue'
import SimulationMediaCard from '@/components/simulation/SimulationMediaCard.vue'
import SimulationPlanningCard from '@/components/simulation/SimulationPlanningCard.vue'
import PredictionCard from '@/components/simulation/PredictionCard.vue'
import { useSimulation } from '@/composables/useSimulation'
import type { PredictionDetail } from '@/models/SimulationModel'
import type { Tone } from '@/utils/tone'
import { libelleClasse } from '@/utils/classes'

const router = useRouter()

const infos = [
  { icon: 'heart', label: 'Trois mesures', value: 'Réactions, commentaires, vues' },
  { icon: 'brain', label: 'Modèles', value: 'Entraînés sur votre page' },
]
const { t, te } = useI18n()

const {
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
  const f = detail?.fiabilite
  if (!f) return t('simulation.result.notEvaluated')
  return te(`simulation.reliability.${f}`) ? t(`simulation.reliability.${f}`) : f
}

function fiabiliteTone(detail: PredictionDetail | null | undefined): Tone | 'ghost' {
  if (detail?.fiabilite === 'FIABLE') return 'success'
  return detail?.fiabilite === 'A_CONFIRMER' ? 'info' : 'warning'
}
</script>
