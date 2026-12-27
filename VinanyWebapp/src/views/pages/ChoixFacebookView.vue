<template>
  <div class="space-y-6">
    <PageHeader
      :title="$t('facebook.choix.titre')"
      :subtitle="$t('facebook.choix.sousTitre')"
      icon="fas fa-flag"
    >
      <template #actions>
        <router-link to="/pages" class="btn btn-outline btn-sm">
          {{ $t('pages.titre') }}
        </router-link>
      </template>
    </PageHeader>

    <AlertBanner v-if="erreur" type="error" :message="erreur" />

    <SectionCard v-if="bilan" :title="$t('facebook.bilan.titre')" icon="fas fa-circle-check">
      <ul class="space-y-3">
        <li
          v-for="r in bilan"
          :key="r.fbPageId"
          class="flex flex-wrap items-center justify-between gap-3"
        >
          <div class="min-w-0">
            <p class="break-words font-bold">{{ r.nom }}</p>
            <p class="text-sm">{{ r.pageId ? $t('facebook.bilan.enregistree') : r.message }}</p>
          </div>
          <router-link
            v-if="r.pageId"
            :to="{ name: 'page', params: { id: r.pageId } }"
            class="btn btn-outline btn-sm"
          >
            {{ $t('pages.ouvrir') }}
          </router-link>
        </li>
      </ul>
    </SectionCard>

    <SectionCard
      v-if="choix"
      :title="$t(choix.aReconnecter ? 'facebook.choix.reconnexion' : 'facebook.choix.pages')"
      icon="fas fa-link"
    >
      <AlertBanner
        v-if="refuses.length"
        type="warning"
        :message="$t('facebook.choix.droitsRefuses', { droits: refuses.join(', ') })"
      />
      <form class="space-y-4" @submit.prevent="confirmer">
        <ul class="space-y-2">
          <li v-for="page in choix.pages" :key="page.fbPageId">
            <label
              class="flex cursor-pointer items-start gap-3 rounded-xl border border-base-300 p-4"
            >
              <input
                v-model="selection"
                type="checkbox"
                class="checkbox checkbox-sm mt-0.5"
                :value="page.fbPageId"
              />
              <span class="min-w-0 flex-1 space-y-1">
                <span class="block break-words font-bold">{{ page.nom }}</span>
                <span class="block text-small text-base-content/70">{{ page.fbPageId }}</span>
                <span v-if="page.typeCode" class="block text-sm">
                  {{ $t(`facebook.choix.etats.${page.typeCode}`) }}
                </span>
                <span v-if="!page.analyse" class="block text-sm">
                  {{ $t('facebook.choix.sansAnalyse') }}
                </span>
              </span>
            </label>
          </li>
        </ul>
        <div class="flex flex-wrap gap-2">
          <GenesisButton
            type="submit"
            class="btn-primary"
            :is-loading="enCours"
            :disabled="!selection.length || enCours"
            :label="$t('facebook.choix.action')"
          />
          <button type="button" class="btn btn-outline" :disabled="enCours" @click="abandonner">
            {{ $t('button.cancel') }}
          </button>
        </div>
      </form>
    </SectionCard>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import SectionCard from '@/components/common/SectionCard.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import { useFormulaireCompte } from '@/composables/useFormulaireCompte'
import { FacebookService } from '@/services/FacebookService'
import { usePagesStore } from '@/stores/usePagesStore'
import type { ChoixFacebook, ResultatPageFacebook } from '@/models/FacebookModel'

const route = useRoute()
const router = useRouter()
const pages = usePagesStore()
const { enCours, erreur, envoyer } = useFormulaireCompte()

const reference = String(route.params.ref)
const choix = ref<ChoixFacebook | null>(null)
const selection = ref<string[]>([])
const bilan = ref<ResultatPageFacebook[] | null>(null)

const refuses = computed(
  () =>
    choix.value?.permissions.filter((p) => !p.accordee).map((p) => p.libelle.toLowerCase()) ?? [],
)

onMounted(() => {
  // Facebook ajoute « #_=_ » à l'adresse de retour.
  if (route.hash) router.replace({ hash: '' })
  return envoyer(async () => {
    choix.value = await FacebookService.choix(reference)
    // Une page déjà enregistrée ne change que si l'utilisateur le demande.
    selection.value = choix.value.pages
      .filter((p) => choix.value?.aReconnecter || p.typeCode !== 'ENREGISTREE')
      .map((p) => p.fbPageId)
  })
})

async function confirmer() {
  erreur.value = null
  await envoyer(async () => {
    bilan.value = await FacebookService.confirmer(reference, selection.value)
    await pages.actualiser()
    // Seule une panne de Meta laisse l'autorisation ouverte pour un nouvel essai.
    const aReessayer = bilan.value
      .filter((r) => r.code === 'META_INDISPONIBLE')
      .map((r) => r.fbPageId)
    selection.value = aReessayer
    if (!aReessayer.length) choix.value = null
    else choix.value!.pages = choix.value!.pages.filter((p) => aReessayer.includes(p.fbPageId))
  })
}

async function abandonner() {
  if (await envoyer(() => FacebookService.abandonner(reference))) await router.push('/pages')
}
</script>
