<template>
  <SectionCard
    :title="$t('entrainement.suiviTitle')"
    :subtitle="$t('entrainement.suiviSubtitle')"
    icon="fas fa-clock"
    tone="secondary"
  >
    <div class="overflow-x-auto">
      <table class="table table-sm">
        <thead>
          <tr>
            <th>{{ $t('entrainement.suiviColumns.target') }}</th>
            <th>{{ $t('entrainement.suiviColumns.accuracy') }}</th>
            <th>{{ $t('entrainement.suiviColumns.gain') }}</th>
            <th>{{ $t('entrainement.suiviColumns.graves') }}</th>
            <th>{{ $t('entrainement.suiviColumns.status') }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="m in modeles" :key="`${m.cible}-${m.momentHeures}`">
            <td class="font-semibold">
              {{
                $t('entrainement.suiviMoment', { cible: formatCible(m.cible), n: m.momentHeures })
              }}
            </td>
            <td>{{ pourcentage(m.accuracy) }}</td>
            <td>
              <template v-if="m.gainPremieresHeures != null">
                {{
                  $t('entrainement.suiviGain', {
                    gain: signe(m.gainPremieresHeures),
                    marge: decimal(m.margeGain ?? 0),
                  })
                }}
              </template>
              <template v-else>{{ $t('entrainement.notAvailable') }}</template>
            </td>
            <td>{{ pourcentage(m.erreursGraves) }}</td>
            <td>
              <StatusBadge
                small
                :tone="m.stocke ? 'success' : 'ghost'"
                :label="m.stocke ? $t('entrainement.suiviKept') : $t('entrainement.suiviNotKept')"
              />
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </SectionCard>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import SectionCard from '@/components/common/SectionCard.vue'
import StatusBadge from '@/components/common/StatusBadge.vue'
import type { CibleResultat } from '@/models/EntrainementModel'

defineProps<{ modeles: CibleResultat[]; formatCible: (cible: string) => string }>()

const { t } = useI18n()

function decimal(valeur: number) {
  return valeur.toFixed(1).replace('.', ',')
}

function signe(valeur: number) {
  return (valeur > 0 ? '+' : '') + decimal(valeur)
}

function pourcentage(valeur?: number | null) {
  return valeur == null ? t('entrainement.notAvailable') : `${decimal(valeur)} %`
}
</script>
