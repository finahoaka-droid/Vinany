<template>
  <div class="mx-auto w-full max-w-6xl space-y-6">
    <PageHeader
      :title="$t('suivi.title')"
      :subtitle="$t('suivi.subtitle')"
      icon="fas fa-clock"
      tone="secondary"
    >
      <template #actions>
        <GenesisButton
          class="btn-primary"
          icon="fas fa-rotate"
          :is-loading="occupe"
          :label="occupe ? $t('suivi.enCours') : $t('suivi.relever')"
          @click="relever"
        />
      </template>
    </PageHeader>

    <AlertBanner v-if="erreur" type="error" :title="$t('suivi.erreur')" :message="erreur" />
    <AlertBanner v-else-if="suivi?.avertissement" type="warning" :message="suivi.avertissement" />

    <template v-if="suivi">
      <SectionCard :title="$t('suivi.bilanTitle')" :subtitle="releve" icon="fas fa-bullseye">
        <div v-if="suivi.bilan.length" class="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
          <MetricTile
            v-for="b in suivi.bilan"
            :key="b.cible + b.momentHeures"
            :label="`${$t(`suivi.cibles.${b.cible}`)} · ${libelleMoment(b.momentHeures)}`"
            :value="$t('suivi.bilanValeur', { justes: b.justes, nombre: b.nombre })"
          />
        </div>
        <p v-else class="text-sm text-base-content/70">{{ $t('suivi.bilanVide') }}</p>
        <p v-if="absents.length" class="text-xs text-base-content/70">
          {{ $t('suivi.absents', { liste: absents.join(', ') }) }}
        </p>
      </SectionCard>

      <SuiviPublicationCard v-for="p in suivi.publications" :key="p.fbPostId" :publication="p" />
      <EmptyState
        v-if="!suivi.publications.length"
        icon="fas fa-newspaper"
        :title="$t('suivi.videTitle')"
      >
        {{ aucunModele ? $t('suivi.sansModele') : $t('suivi.vide') }}
      </EmptyState>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import PageHeader from '@/components/common/PageHeader.vue'
import SectionCard from '@/components/common/SectionCard.vue'
import MetricTile from '@/components/common/MetricTile.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import SuiviPublicationCard from '@/components/suivi/SuiviPublicationCard.vue'
import { useSuivi } from '@/composables/useSuivi'
import { formaterDateUtc } from '@/utils/dates'

const MOMENTS_SUIVI = [3, 24]

const { t } = useI18n()
const { suivi, isLoading, erreur, relever } = useSuivi()

const occupe = computed(() => isLoading.value || !!suivi.value?.enCours)
const aucunModele = computed(() => !Object.keys(suivi.value?.moments ?? {}).length)
const releve = computed(() =>
  suivi.value?.dernierReleve
    ? t('suivi.dernierReleve', { date: formaterDateUtc(suivi.value.dernierReleve) })
    : t('suivi.aucunReleve'),
)

/** Estimations sans modèle retenu : le gain mesuré ne dépassait pas sa marge d'erreur. */
const absents = computed(() =>
  Object.entries(suivi.value?.moments ?? {}).flatMap(([cible, moments]) =>
    MOMENTS_SUIVI.filter((m) => !moments.includes(m)).map(
      (m) => `${t(`suivi.cibles.${cible}`).toLowerCase()} à ${m} h`,
    ),
  ),
)

function libelleMoment(heures: number) {
  return heures === 0 ? t('suivi.avant') : t('suivi.apres', { n: heures })
}
</script>
