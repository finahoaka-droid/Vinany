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

    <PageActiveCard v-if="pages.active" :page="pages.active" />

    <!-- Refus de lancement. Une erreur en cours de collecte s'affiche avec la progression. -->
    <AlertBanner
      v-if="erreur && !progression.erreur"
      type="error"
      :title="$t('collecte.errorTitle')"
      :message="erreur"
    />

    <AlertBanner
      v-if="!pages.active"
      type="info"
      :title="$t('compte.sansPage.titre')"
      :message="$t('compte.sansPage.texte')"
    />

    <!-- Une seule colonne : formulaire, puis progression et résultat en dessous -->
    <section v-if="jetonEnregistre">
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
      <button
        v-if="!autrePage"
        type="button"
        class="btn btn-ghost btn-sm mt-3"
        :disabled="isEnCours"
        @click="autrePage = true"
      >
        {{ $t('collecte.rapide.autrePage') }}
      </button>
    </section>

    <CollecteRapideForm
      v-if="!isEnCours && (!jetonEnregistre || autrePage)"
      :fb-page-id="jetonEnregistre ? undefined : pages.active?.fbPageId"
    />

    <section v-if="pages.active" class="space-y-6">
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
import { computed, ref, watch } from 'vue'
import PageHeader from '@/components/common/PageHeader.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import PageActiveCard from '@/components/page/PageActiveCard.vue'
import CollectePeriodForm from '@/components/collecte/CollectePeriodForm.vue'
import CollecteRapideForm from '@/components/collecte/CollecteRapideForm.vue'
import CollecteProgressCard from '@/components/collecte/CollecteProgressCard.vue'
import CollecteResultCard from '@/components/collecte/CollecteResultCard.vue'
import { useCollecte } from '@/composables/useCollecte'
import { usePagesStore } from '@/stores/usePagesStore'

const pages = usePagesStore()
const jetonEnregistre = computed(() => !!pages.active?.acces)
const autrePage = ref(false)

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
} = useCollecte(
  () => jetonEnregistre.value,
  () => !!pages.active,
)

// Le nombre de publications de la page change à la fin d'une collecte.
watch(isEnCours, (enCours) => {
  if (!enCours) pages.actualiser().catch(() => {})
})
</script>
