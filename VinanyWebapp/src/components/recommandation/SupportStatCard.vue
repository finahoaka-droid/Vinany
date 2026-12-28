<template>
  <!-- Analyse statistique empirique : taux observés par groupe avec intervalles de Wilson -->
  <SectionCard :title="$t('recommandation.support.title')" icon="fas fa-chart-bar" tone="secondary">
    <!-- Résumé global -->
    <div class="flex flex-wrap gap-4 mb-4">
      <StatCard
        :title="$t('recommandation.support.objectif')"
        :value="`${resultat.correspondances} / ${resultat.totalObservations}`"
        :description="$t('recommandation.support.taux') + ' : ' + resultat.tauxGlobal + ' %'"
        tone="primary"
      />
    </div>

    <!-- Alerte si données insuffisantes -->
    <AlertBanner
      v-if="resultat.supportInsuffisant"
      type="warning"
      :message="$t('recommandation.support.insuffisant')"
    />

    <!-- Groupes statistiques -->
    <!-- <template v-if="!resultat.supportInsuffisant && groupesParDimension.size > 0">
      <p class="text-sm text-base-content/70 mb-3">{{ $t('recommandation.support.groupes') }}</p>

      <div v-for="[dimension, groupes] in groupesParDimension" :key="dimension" class="mb-4">
        <h4 class="font-semibold text-sm capitalize mb-2 text-base-content/80">{{ dimension }}</h4>
        <div class="overflow-x-auto">
          <table class="table table-xs w-full">
            <thead>
              <tr>
                <th>Valeur</th>
                <th class="text-right">Succès</th>
                <th class="text-right">Total</th>
                <th class="text-right">Taux</th>
                <th class="text-right">IC 95 %</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="g in groupes" :key="g.valeur" :class="rowClass(g)">
                <td class="font-medium">{{ g.valeur }}</td>
                <td class="text-right">{{ g.succes }}</td>
                <td class="text-right">{{ g.n }}</td>
                <td class="text-right">{{ g.taux }} %</td>
                <td class="text-right text-xs opacity-80">[{{ g.bas }}% – {{ g.haut }}%]</td>
                <td class="text-xs">
                  <span v-if="!g.suffisant" class="badge badge-ghost badge-xs">{{
                    $t('recommandation.support.insuffisantGroupe')
                  }}</span>
                  <span
                    v-else-if="g.note === 'au-dessus de la moyenne'"
                    class="badge badge-success badge-xs"
                    >{{ $t('recommandation.support.auDessus') }}</span
                  >
                  <span
                    v-else-if="g.note === 'en dessous de la moyenne'"
                    class="badge badge-warning badge-xs"
                    >{{ $t('recommandation.support.enDessous') }}</span
                  >
                  <span v-else class="badge badge-ghost badge-xs">{{
                    $t('recommandation.support.moyenne')
                  }}</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </template> -->
  </SectionCard>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import SectionCard from '@/components/common/SectionCard.vue'
import StatCard from '@/components/common/StatCard.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import type { RecommandationResultat, GroupeStat } from '@/models/RecommandationModel'

const props = defineProps<{ resultat: RecommandationResultat }>()

const groupesParDimension = computed(() => {
  const map = new Map<string, GroupeStat[]>()
  for (const g of props.resultat.groupes ?? []) {
    if (!map.has(g.dimension)) map.set(g.dimension, [])
    map.get(g.dimension)!.push(g)
  }
  return map
})

function rowClass(g: GroupeStat) {
  if (!g.suffisant) return 'opacity-75'
  if (g.note === 'au-dessus de la moyenne') return 'bg-green-20 text-navy'
  if (g.note === 'en dessous de la moyenne') return 'bg-warn-20 text-navy'
  return ''
}
</script>
