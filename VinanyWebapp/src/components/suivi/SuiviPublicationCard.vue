<template>
  <SectionCard :title="titre" :subtitle="sousTitre" :icon="icone" tone="secondary">
    <p v-if="!publication.cibles.length" class="text-sm">{{ $t('suivi.sansEstimation') }}</p>
    <div v-else class="grid grid-cols-1 gap-4 lg:grid-cols-3">
      <div
        v-for="c in publication.cibles"
        :key="c.cible"
        class="space-y-3 rounded-xl border border-base-300/70 bg-base-200/60 p-4"
      >
        <h4 class="text-sm font-bold text-base-content">{{ $t(`suivi.cibles.${c.cible}`) }}</h4>
        <ul class="space-y-3">
          <li v-for="e in c.estimations" :key="e.momentHeures" class="text-xs">
            <div class="flex items-center justify-between gap-2">
              <span class="font-semibold text-base-content/70">{{
                libelleMoment(e.momentHeures)
              }}</span>
              <span v-if="e.juste !== null" :class="e.juste ? 'text-success' : 'text-warning'">
                <GenesisIcon :name="e.juste ? 'fas fa-check' : 'fas fa-xmark'" />
                {{ e.juste ? $t('suivi.juste') : $t('suivi.faux') }}
              </span>
            </div>
            <div class="text-sm font-bold text-base-content">
              {{ libelleClasse(e.classe) }}
              <span class="font-normal text-base-content/70">{{ e.probabilite.toFixed(0) }} %</span>
            </div>
            <div v-if="e.tranche" class="text-base-content/70">{{ e.tranche }}</div>
            <div v-if="e.tardive" class="text-base-content/70">{{ $t('suivi.tardive') }}</div>
          </li>
        </ul>
        <p class="border-t border-base-300/70 pt-3 text-xs text-base-content/70">
          <template v-if="c.valeurReelle !== null && c.classeReelle">
            {{ $t('suivi.reel') }}
            <strong class="text-base-content">
              {{ c.valeurReelle.toLocaleString('fr-FR') }} ({{ libelleClasse(c.classeReelle) }})
            </strong>
          </template>
          <template v-else>{{ $t('suivi.reelInconnu') }}</template>
        </p>
      </div>
    </div>
  </SectionCard>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import SectionCard from '@/components/common/SectionCard.vue'
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import type { SuiviPublication } from '@/models/SuiviModel'
import { libelleClasse } from '@/utils/classes'
import { formaterDateUtc } from '@/utils/dates'

const props = defineProps<{ publication: SuiviPublication }>()
const { t, te } = useI18n()

const titre = computed(() => props.publication.extrait ?? t('suivi.sansTexte'))
const sousTitre = computed(() => {
  const cle = `suivi.types.${props.publication.typePost}`
  const type = te(cle) ? t(cle) : (props.publication.typePost ?? '')
  return [type, formaterDateUtc(props.publication.datePublication)].filter(Boolean).join(' · ')
})
const icone = computed(() =>
  props.publication.typePost === 'video' ? 'fas fa-video' : 'fas fa-newspaper',
)

function libelleMoment(heures: number) {
  return heures === 0 ? t('suivi.avant') : t('suivi.apres', { n: heures })
}
</script>
