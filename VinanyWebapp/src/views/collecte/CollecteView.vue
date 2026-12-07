<template>
  <div class="w-full max-w-6xl mx-auto p-4 md:p-6 space-y-6">
    <PageHeader
      :title="$t('collecte.title')"
      :subtitle="$t('collecte.subtitle')"
      icon="fas fa-cloud-arrow-down"
    />

    <AlertBanner v-if="erreur" type="error" :title="$t('collecte.errorTitle')" :message="erreur">
      <template #actions>
        <GenesisButton
          class="btn-sm btn-outline"
          :label="$t('collecte.reset')"
          @click="reinitialiser"
        />
      </template>
    </AlertBanner>

    <AlertBanner
      v-if="connexionError"
      type="warning"
      :title="$t('collecte.connexionCheck')"
      :message="connexionError"
    />
    <AlertBanner
      v-else-if="connexionInfo"
      type="success"
      :message="`${$t('collecte.connexionOk')}${connexionInfo.name ? ' : ' + connexionInfo.name : ''}`"
    />

    <div class="grid grid-cols-1 lg:grid-cols-12 gap-6">
      <div class="lg:col-span-5">
        <CollectePeriodForm
          v-model:since="since"
          v-model:until="until"
          :disabled="isEnCours"
          :is-testing-connexion="isTestingConnexion"
          @submit="commencerCollecte"
          @preset="setPeriode"
          @preset-default="setPeriodeDefaut"
          @test-connexion="testerConnexion"
        />
      </div>

      <div class="lg:col-span-7 space-y-6">
        <CollecteProgressCard
          :progression="progression"
          :progression-texte="progressionTexte"
          :pourcentage="pourcentage"
          :is-en-cours="isEnCours"
          @reset="reinitialiser"
        />
        <CollecteResultCard v-if="resultat" :resultat="resultat" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import PageHeader from '@/components/common/PageHeader.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import CollectePeriodForm from '@/components/collecte/CollectePeriodForm.vue'
import CollecteProgressCard from '@/components/collecte/CollecteProgressCard.vue'
import CollecteResultCard from '@/components/collecte/CollecteResultCard.vue'
import { useCollecte } from '@/composables/useCollecte'

const {
  since,
  until,
  isEnCours,
  isTestingConnexion,
  connexionInfo,
  connexionError,
  progression,
  progressionTexte,
  pourcentage,
  resultat,
  erreur,
  testerConnexion,
  commencerCollecte,
  reinitialiser,
  setPeriode,
  setPeriodeDefaut,
} = useCollecte()
</script>
