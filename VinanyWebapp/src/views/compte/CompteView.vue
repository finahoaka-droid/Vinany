<template>
  <div class="space-y-6">
    <PageHeader
      :title="$t('compte.monCompte')"
      :subtitle="session.compte?.identifiant"
      icon="fas fa-user"
    >
      <template #actions><BoutonDeconnexion class="btn btn-outline btn-sm" /></template>
    </PageHeader>

    <div class="grid items-start gap-6 lg:grid-cols-2">
      <SectionCard
        :title="$t('compte.motDePasse')"
        :subtitle="$t('compte.changement.sousTitre')"
        icon="fas fa-user"
      >
        <AlertBanner v-if="champs?.erreur" type="error" :message="champs.erreur" />
        <AlertBanner v-else-if="change" type="success" :message="$t('compte.changement.succes')" />
        <form class="space-y-4" novalidate @submit.prevent="changer">
          <ChangementMotDePasse ref="champs" />
          <GenesisButton
            type="submit"
            class="btn-primary"
            :is-loading="champs?.enCours"
            :label="$t('compte.changer')"
          />
        </form>
      </SectionCard>

      <SectionCard
        :title="$t('compte.suppression.titre')"
        :subtitle="$t('compte.suppression.sousTitre')"
        icon="fas fa-trash"
        tone="error"
      >
        <AlertBanner v-if="erreur" type="error" :message="erreur" />
        <p v-if="possedeDesDonnees" class="text-sm">
          {{ $t('compte.suppression.avecDonnees') }}
        </p>
        <form v-else class="space-y-4" novalidate @submit.prevent="supprimer">
          <ChampMotDePasse
            id="confirmation-suppression"
            v-model="motDePasse"
            :label="$t('compte.motDePasseActuel')"
            :violation="violations.motDePasse"
          />
          <label class="flex items-center gap-3 text-sm">
            <input v-model="confirme" type="checkbox" class="checkbox checkbox-sm" />
            {{ $t('compte.suppression.confirmer') }}
          </label>
          <button type="submit" class="btn btn-error" :disabled="!confirme || enCours">
            {{ $t('compte.suppression.action') }}
          </button>
        </form>
      </SectionCard>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import PageHeader from '@/components/common/PageHeader.vue'
import SectionCard from '@/components/common/SectionCard.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import BoutonDeconnexion from '@/components/compte/BoutonDeconnexion.vue'
import ChampMotDePasse from '@/components/compte/ChampMotDePasse.vue'
import ChangementMotDePasse from '@/components/compte/ChangementMotDePasse.vue'
import { useFormulaireCompte } from '@/composables/useFormulaireCompte'
import { useSessionStore } from '@/stores/useSessionStore'
import { usePagesStore } from '@/stores/usePagesStore'

const session = useSessionStore()
const pages = usePagesStore()
const possedeDesDonnees = computed(() => pages.pages.some((p) => !p.supprimable))
const { enCours, erreur, violations, valider, requis, envoyer } = useFormulaireCompte()

const champs = ref<InstanceType<typeof ChangementMotDePasse> | null>(null)
const change = ref(false)
const motDePasse = ref('')
const confirme = ref(false)

async function changer() {
  change.value = false
  change.value = (await champs.value?.changer()) ?? false
}

async function supprimer() {
  if (!valider({ motDePasse: requis(motDePasse.value) })) return
  await envoyer(() => session.supprimer(motDePasse.value))
  motDePasse.value = ''
}
</script>
