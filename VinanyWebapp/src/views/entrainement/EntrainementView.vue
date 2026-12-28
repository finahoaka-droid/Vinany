<template>
  <div>
    <PageHero
      pretitle="Étape 02 · Entraînement"
      title="Un modèle pour chaque mesure."
      subtitle="Weka choisit le meilleur algorithme dans le temps, puis vérifie chaque modèle sur les dernières publications."
      centered
      plein
    >
      <GenesisButton
        class="btn-primary"
        icon="fas fa-play"
        :is-loading="isLoading"
        :label="isLoading ? $t('entrainement.inProgress') : $t('entrainement.start')"
        @click="lancerEntrainement"
      />
    </PageHero>

    <PageSheet title="Résultats" accent="de l'entraînement.">
      <div class="space-y-6">
        <EntrainementRunningCard v-if="isLoading" />

        <AlertBanner
          v-if="erreur"
          type="error"
          :title="$t('entrainement.failed')"
          :message="erreur"
        >
          <template #actions>
            <GenesisButton
              class="btn-sm btn-outline"
              :label="$t('entrainement.retry')"
              @click="lancerEntrainement"
            />
          </template>
        </AlertBanner>

        <EmptyState
          v-if="!isLoading && !erreur && !resultat"
          icon="fas fa-brain"
          title="Aucun entraînement pour le moment"
        >
          Lancez l'entraînement pour obtenir un modèle par mesure : réactions, commentaires, vues.
        </EmptyState>

        <template v-if="resultat">
          <EntrainementSummary :resultat="resultat" />

          <h3 class="pt-6 text-h3">{{ $t('entrainement.detailTitle') }}</h3>
          <!-- Une carte par mesure, côte à côte -->
          <div class="grid items-start gap-6 lg:grid-cols-3">
            <EntrainementCibleCard
              v-for="c in resultat.cibles"
              :key="c.cible"
              :cible="c"
              :label="formatCibleLabel(c.cible)"
              :description="formatCibleDescription(c.cible)"
              :icon="formatCibleIcon(c.cible)"
              :tone="formatCibleTone(c.cible)"
              :verdict-label="getVerdictLabel(c.verdict)"
              :verdict-tone="getVerdictTone(c.verdict)"
              :verdict-icon="getVerdictIcon(c.verdict)"
              :expanded="!!expandedResumes[c.cible]"
              @toggle="toggleResume(c.cible)"
            />
          </div>

          <EntrainementNextSteps />
        </template>
      </div>
    </PageSheet>
  </div>
</template>

<script setup lang="ts">
import PageHero from '@/components/layout/PageHero.vue'
import PageSheet from '@/components/layout/PageSheet.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import EntrainementRunningCard from '@/components/entrainement/EntrainementRunningCard.vue'
import EntrainementSummary from '@/components/entrainement/EntrainementSummary.vue'
import EntrainementCibleCard from '@/components/entrainement/EntrainementCibleCard.vue'
import EntrainementNextSteps from '@/components/entrainement/EntrainementNextSteps.vue'
import { useEntrainement } from '@/composables/useEntrainement'

const {
  isLoading,
  resultat,
  erreur,
  expandedResumes,
  lancerEntrainement,
  toggleResume,
  formatCibleLabel,
  formatCibleDescription,
  formatCibleIcon,
  formatCibleTone,
  getVerdictTone,
  getVerdictIcon,
  getVerdictLabel,
} = useEntrainement()
</script>
