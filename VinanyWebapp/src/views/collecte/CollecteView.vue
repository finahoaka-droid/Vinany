<template>
  <div class="w-full max-w-6xl mx-auto space-y-8 md:space-y-12">
    <PageHeader
      :title="$t('collecte.title')"
      :subtitle="$t('collecte.subtitle')"
      icon="fas fa-cloud-arrow-down"
    />

    <!-- <AlertBanner v-if="erreur" type="error" :title="$t('collecte.errorTitle')" :message="erreur">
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
    /> -->

    <!-- Page Facebook et token : saisis ici, plus besoin de toucher au code -->
    <section>
      <CollecteConfigForm :disabled="isEnCours" @saved="testerConnexion" />
    </section>

    <!-- Une seule colonne : formulaire, puis progression et résultat en dessous -->
    <section>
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
    </section>

    <section class="space-y-6">
      <CollecteProgressCard
        :progression="progression"
        :progression-texte="progressionTexte"
        :pourcentage="pourcentage"
        :is-en-cours="isEnCours"
        @reset="reinitialiser"
      />
      <CollecteResultCard v-if="resultat" :resultat="resultat" />
    </section>
  </div>
</template>

<script setup lang="ts">
import PageHeader from '@/components/common/PageHeader.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import CollecteConfigForm from '@/components/collecte/CollecteConfigForm.vue'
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
