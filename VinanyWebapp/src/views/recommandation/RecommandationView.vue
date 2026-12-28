<template>
  <div>
    <FormHero
      pretitle="Étape 04 · Recommandation & suggestion"
      title="Ce qui marche,"
      highlight="pour votre page."
      subtitle="Choisissez un mode et les classes visées."
      :infos="infos"
      :align-top="mode === 'SUGGERER'"
    >
      <!-- Choix du mode : deux grandes cartes -->
      <section id="rec-mode">
        <p class="card-title mb-4">{{ $t('recommandation.modeLabel') }}</p>
        <div class="grid gap-4 sm:grid-cols-2 sm:gap-6">
          <button
            v-for="m in modes"
            :key="m.value"
            type="button"
            class="mode-card cut-tr p-6 text-left [--cut:20px]"
            :class="{ 'mode-card--on': mode === m.value }"
            :aria-pressed="mode === m.value"
            @click="mode = m.value"
          >
            <span class="block text-h3">{{ m.title }}</span>
            <span class="mt-2 block text-body text-white/85">{{ m.text }}</span>
            <span
              v-if="mode === m.value"
              class="mt-6 inline-flex items-center gap-2 text-small font-bold"
            >
              <font-awesome-icon icon="check" /> Sélectionné
            </span>
          </button>
        </div>
      </section>

      <!-- Classes visées -->
      <section id="rec-cibles">
        <RecommandationCiblesCard
          :cibles="cibles"
          :classes-disponibles="classesDisponibles"
          :descriptions="descriptionsClasses"
        />
      </section>

      <!-- Brouillon (uniquement en mode SUGGERER) -->
      <section v-if="mode === 'SUGGERER'" id="rec-brouillon" class="space-y-8">
        <div>
          <p class="card-title">{{ $t('recommandation.brouillonTitle') }}</p>
        </div>
        <SimulationTextCard v-model:form="brouillon" v-model:texte="texteMessage" />
        <SimulationMediaCard v-model:form="brouillon" />
        <SimulationPlanningCard v-model:form="brouillon" />
      </section>

      <div class="mt-10 flex justify-end">
        <GenesisButton
          type="button"
          class="btn-primary"
          icon="fas fa-wand-magic-sparkles"
          :is-loading="isLoading"
          :label="isLoading ? $t('recommandation.enCours') : $t('recommandation.lancer')"
          @click="lancer"
        />
      </div>
    </FormHero>

    <PageSheet
      :title="mode === 'SUGGERER' ? 'Suggestions' : 'Profils'"
      :accent="mode === 'SUGGERER' ? 'pour votre brouillon.' : 'gagnants.'"
      subtitle="Publications de la page qui ont atteint les classes choisies."
    >
      <div class="space-y-6">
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

        <!-- ══ SECTION 2 : Résultats ══ -->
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
      </div>
    </PageSheet>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import FormHero from '@/components/layout/FormHero.vue'
import PageSheet from '@/components/layout/PageSheet.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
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

const modes = [
  { value: 'RECOMMANDER', title: 'Recommander', text: 'Profils optimaux' },
  { value: 'SUGGERER', title: 'Suggérer', text: 'Améliorer un brouillon' },
] as const

const infos = [
  { icon: 'trophy', label: 'Recommander', value: 'Les profils qui marchent' },
  { icon: 'pen-to-square', label: 'Suggérer', value: 'Améliorer un brouillon' },
]
</script>
