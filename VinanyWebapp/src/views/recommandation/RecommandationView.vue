<template>
  <div class="w-full max-w-6xl mx-auto space-y-8 md:space-y-12">
    <PageHeader
      :title="$t('recommandation.title')"
      :subtitle="$t('recommandation.subtitle')"
      icon="fas fa-wand-magic-sparkles"
      tone="accent"
    />

    <!-- Erreur -->
    <AlertBanner
      v-if="erreur"
      type="error"
      :title="$t('recommandation.errorTitle')"
      :message="erreur"
    >
      <GenesisButton
        v-if="erreur.includes('entraînement') || erreur.includes('modèle')"
        class="btn-xs btn-primary mt-2"
        icon="fas fa-brain"
        :label="$t('recommandation.goTraining')"
        @click="router.push('/entrainement')"
      />
    </AlertBanner>

    <!-- Une seule colonne : paramétrage, puis résultats en dessous -->
    <!-- ══ SECTION 1 : Paramétrage ══ -->
    <section class="space-y-5">
      <!-- Choix du mode -->
      <SectionCard :title="$t('recommandation.modeLabel')" icon="fas fa-sliders" tone="primary">
        <div class="flex flex-col gap-2">
          <label class="label cursor-pointer justify-start gap-3">
            <input v-model="mode" type="radio" value="RECOMMANDER" class="radio radio-primary" />
            <span class="label-text">{{ $t('recommandation.modeRecommander') }}</span>
          </label>
          <label class="label cursor-pointer justify-start gap-3">
            <input v-model="mode" type="radio" value="SUGGERER" class="radio radio-accent" />
            <span class="label-text">{{ $t('recommandation.modeSuggerer') }}</span>
          </label>
        </div>
      </SectionCard>

      <!-- Sélection des classes cibles -->
      <RecommandationCiblesCard
        :cibles="cibles"
        :classes-disponibles="classesDisponibles"
        :descriptions="descriptionsClasses"
      />

      <!-- Brouillon (uniquement en mode SUGGERER) -->
      <SectionCard
        v-if="mode === 'SUGGERER'"
        :title="$t('recommandation.brouillonTitle')"
        :subtitle="$t('recommandation.brouillonHint')"
        icon="fas fa-pen-to-square"
        tone="accent"
      >
        <!-- Réutilisation des cartes de simulation -->
        <SimulationTextCard v-model:form="brouillon" v-model:texte="texteMessage" />
        <div class="mt-4 grid grid-cols-1 gap-4 lg:grid-cols-2">
          <SimulationMediaCard v-model:form="brouillon" />
          <SimulationPlanningCard v-model:form="brouillon" />
        </div>
      </SectionCard>

      <!-- Bouton de lancement -->
      <GenesisButton
        type="button"
        class="btn-primary w-full shadow-lg sm:w-auto"
        icon="fas fa-wand-magic-sparkles"
        :is-loading="isLoading"
        :label="isLoading ? $t('recommandation.enCours') : $t('recommandation.lancer')"
        @click="lancer"
      />
    </section>

    <!-- ══ SECTION 2 : Résultats ══ -->
    <section class="space-y-4">
      <!-- Chargement -->
      <EmptyState
        v-if="isLoading"
        icon="fas fa-spinner"
        tone="primary"
        spinning
        :title="$t('recommandation.loading.title')"
      >
        {{ $t('recommandation.loading.text') }}
      </EmptyState>

      <!-- État vide -->
      <EmptyState
        v-else-if="!resultat"
        icon="fas fa-chart-line"
        :title="$t('recommandation.empty.title')"
      >
        {{ $t('recommandation.empty.text') }}
      </EmptyState>

      <!-- Résultats -->
      <template v-else>
        <AlertBanner
          v-if="resultat.avertissementNiveau"
          type="warning"
          :message="resultat.avertissementNiveau"
        />

        <!-- Analyse statistique (toujours affichée) -->
        <SupportStatCard :resultat="resultat" />

        <!-- Mode RECOMMANDER : profils optimaux -->
        <ProfilsRecommandesCard
          v-if="resultat.profilsRecommandes !== null"
          :profils-recommandes="resultat.profilsRecommandes"
        />

        <!-- Mode SUGGERER : suggestions d'amélioration -->
        <SuggestionsCard
          v-if="resultat.suggestions !== null || resultat.scoreActuel !== null"
          :resultat="resultat"
        />
      </template>
    </section>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import SectionCard from '@/components/common/SectionCard.vue'
import SimulationTextCard from '@/components/simulation/SimulationTextCard.vue'
import SimulationMediaCard from '@/components/simulation/SimulationMediaCard.vue'
import SimulationPlanningCard from '@/components/simulation/SimulationPlanningCard.vue'
import RecommandationCiblesCard from '@/components/recommandation/RecommandationCiblesCard.vue'
import SupportStatCard from '@/components/recommandation/SupportStatCard.vue'
import ProfilsRecommandesCard from '@/components/recommandation/ProfilsRecommandesCard.vue'
import SuggestionsCard from '@/components/recommandation/SuggestionsCard.vue'
import { useRecommandation } from '@/composables/useRecommandation'

const router = useRouter()

const {
  isLoading,
  resultat,
  erreur,
  mode,
  cibles,
  classesDisponibles,
  descriptionsClasses,
  brouillon,
  texteMessage,
  lancer,
} = useRecommandation()
</script>
