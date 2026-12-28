<template>
  <div class="w-full max-w-6xl mx-auto space-y-6">
    <PageHeader
      :title="$t('entrainement.title')"
      :subtitle="$t('entrainement.subtitle')"
      icon="fas fa-brain"
      tone="secondary"
    >
      <template #actions>
        <GenesisButton
          class="btn-primary shadow-md"
          icon="fas fa-play"
          :is-loading="isLoading"
          :label="isLoading ? $t('entrainement.inProgress') : $t('entrainement.start')"
          @click="lancerEntrainement"
        />
      </template>
    </PageHeader>

    <EntrainementRunningCard v-if="isLoading" />

    <AlertBanner v-if="erreur" type="error" :title="$t('entrainement.failed')" :message="erreur">
      <template #actions>
        <GenesisButton
          class="btn-sm btn-outline"
          :label="$t('entrainement.retry')"
          @click="lancerEntrainement"
        />
      </template>
    </AlertBanner>

    <div v-if="resultat" class="space-y-6">
      <EntrainementSummary :resultat="resultat" />

      <div class="space-y-4">
        <h3 class="text-lg font-bold text-base-content flex items-center gap-2">
          <GenesisIcon name="fas fa-layer-group" class="text-primary" />
          {{ $t('entrainement.detailTitle') }}
        </h3>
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

      <EntrainementSuiviCard
        v-if="resultat.suivi?.length"
        :modeles="resultat.suivi"
        :format-cible="formatCibleLabel"
      />

      <EntrainementNextSteps />
    </div>
  </div>
</template>

<script setup lang="ts">
import PageHeader from '@/components/common/PageHeader.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import EntrainementRunningCard from '@/components/entrainement/EntrainementRunningCard.vue'
import EntrainementSummary from '@/components/entrainement/EntrainementSummary.vue'
import EntrainementCibleCard from '@/components/entrainement/EntrainementCibleCard.vue'
import EntrainementSuiviCard from '@/components/entrainement/EntrainementSuiviCard.vue'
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
