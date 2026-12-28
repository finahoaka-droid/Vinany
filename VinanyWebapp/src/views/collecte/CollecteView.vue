<template>
  <div>
    <FormHero
      pretitle="Étape 01 · Collecte"
      title="Collectez."
      subtitle="Identifiant, token et période : Vinany s'occupe du reste."
      :infos="infos"
    >
      <section id="col-page">
        <CollecteConfigForm :disabled="isEnCours" @saved="testerConnexion" />
      </section>
      <section id="col-periode">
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
    </FormHero>

    <PageSheet title="Progression" accent="de la collecte.">
      <div class="space-y-6">
        <CollecteProgressCard
          :progression="progression"
          :progression-texte="progressionTexte"
          :pourcentage="pourcentage"
          :is-en-cours="isEnCours"
          @reset="reinitialiser"
        />
        <CollecteResultCard v-if="resultat" :resultat="resultat" />
      </div>
    </PageSheet>
  </div>
</template>

<script setup lang="ts">
import FormHero from '@/components/layout/FormHero.vue'
import PageSheet from '@/components/layout/PageSheet.vue'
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

const infos = [
  { icon: 'circle-check', label: 'Token', value: 'Vérifié auprès de Meta' },
  { icon: 'file-csv', label: 'Traces', value: '2 fichiers CSV par collecte' },
]
</script>
