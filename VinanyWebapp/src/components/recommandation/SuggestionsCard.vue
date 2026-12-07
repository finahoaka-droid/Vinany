<template>
  <!-- Résultats du mode SUGGERER -->
  <div class="space-y-4">
    <!-- Score actuel vs référence -->
    <SectionCard
      :title="$t('recommandation.suggestions.title')"
      icon="fas fa-lightbulb"
      tone="accent"
    >
      <div class="grid grid-cols-1 sm:grid-cols-3 gap-3 mb-4">
        <StatCard
          :title="$t('recommandation.suggestions.scoreActuel')"
          :value="`${resultat.scoreActuel ?? 0} %`"
          tone="primary"
        />
        <StatCard
          v-if="resultat.scoreReference !== null"
          :title="$t('recommandation.suggestions.scoreReference')"
          :value="`${resultat.scoreReference} %`"
          tone="secondary"
        />
        <StatCard
          v-if="resultat.scoreAmeliore !== null"
          :title="$t('recommandation.suggestions.scoreAmeliore')"
          :value="`${resultat.scoreAmeliore} %`"
          tone="success"
        />
      </div>

      <!-- Probabilités actuelles -->
      <div v-if="resultat.probasActuelles" class="flex flex-wrap gap-2 mb-4">
        <div
          v-for="(proba, cible) in resultat.probasActuelles"
          :key="cible"
          class="badge badge-outline badge-sm"
        >
          {{ cibleLabel(String(cible)) }} : {{ proba }} %
        </div>
      </div>

      <!-- Aucune référence -->
      <AlertBanner
        v-if="!resultat.suggestions || resultat.suggestions.length === 0"
        type="info"
        :message="$t('recommandation.suggestions.aucuneReference')"
      />
    </SectionCard>

    <!-- Suggestions utiles -->
    <SectionCard
      v-if="suggestionsUtiles.length > 0"
      :title="$t('recommandation.suggestions.utiles')"
      icon="fas fa-arrow-trend-up"
      tone="success"
    >
      <div class="space-y-3">
        <div
          v-for="(s, i) in suggestionsUtiles"
          :key="i"
          class="p-3 bg-success/10 rounded-lg border border-success/20"
        >
          <p class="font-medium text-sm">{{ i + 1 }}. {{ s.texte }}</p>
          <div class="flex gap-3 mt-1 text-xs text-base-content/60">
            <span>Score : {{ resultat.scoreActuel }} % → {{ s.scoreApres }} %</span>
            <span class="text-success font-semibold">(+{{ s.gain }} pts)</span>
          </div>
        </div>
      </div>

      <!-- Probabilités améliorées -->
      <div v-if="resultat.probasAmeliorees" class="flex flex-wrap gap-2 mt-4">
        <span class="text-xs text-base-content/60 mr-2">Si tout appliqué :</span>
        <div
          v-for="(proba, cible) in resultat.probasAmeliorees"
          :key="cible"
          class="badge badge-success badge-sm"
        >
          {{ cibleLabel(String(cible)) }} : {{ proba }} %
        </div>
      </div>
    </SectionCard>

    <!-- Autres différences (sans effet mesuré) -->
    <SectionCard
      v-if="suggestionsAutres.length > 0"
      :title="$t('recommandation.suggestions.autres')"
      icon="fas fa-info-circle"
      tone="neutral"
    >
      <ul class="list-disc list-inside space-y-1 text-sm text-base-content/70">
        <li v-for="(s, i) in suggestionsAutres" :key="i">{{ s.texte }}</li>
      </ul>
    </SectionCard>

    <!-- Note de bas de page -->
    <p class="text-xs text-base-content/50 italic px-1">
      {{ $t('recommandation.suggestions.note') }}
    </p>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import SectionCard from '@/components/common/SectionCard.vue'
import StatCard from '@/components/common/StatCard.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import type { RecommandationResultat, SuggestionItem } from '@/models/RecommandationModel'

const props = defineProps<{ resultat: RecommandationResultat }>()

const suggestionsUtiles = computed<SuggestionItem[]>(
  () => props.resultat.suggestions?.filter((s) => s.utile) ?? [],
)
const suggestionsAutres = computed<SuggestionItem[]>(
  () => props.resultat.suggestions?.filter((s) => !s.utile) ?? [],
)

function cibleLabel(cible: string) {
  if (cible === 'reactions_classe') return 'Réactions'
  if (cible === 'commentaires_classe') return 'Commentaires'
  if (cible === 'vues_classe') return 'Vues'
  return cible
}
</script>
