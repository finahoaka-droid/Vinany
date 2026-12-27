<template>
  <EmptyState v-if="!page" icon="fas fa-flag" :title="$t('pages.introuvable')">
    <router-link to="/pages" class="font-bold underline">{{ $t('pages.gerer') }}</router-link>
  </EmptyState>
  <div v-else class="space-y-6">
    <PageHeader :title="nomDePage(page)" :subtitle="page.fbPageId" icon="fas fa-flag">
      <template #actions>
        <router-link to="/pages" class="btn btn-outline btn-sm">{{
          $t('pages.titre')
        }}</router-link>
        <button
          v-if="page.id !== pages.active?.id"
          class="btn btn-primary btn-sm"
          :disabled="changement"
          @click="changer(page.id)"
        >
          {{ $t('pages.utiliser') }}
        </button>
      </template>
    </PageHeader>
    <AlertBanner v-if="erreurChangement" type="error" :message="erreurChangement" />

    <div class="grid items-start gap-6 lg:grid-cols-2">
      <JetonPageCard :key="page.id" :page="page" />

      <div class="space-y-6">
        <SectionCard :title="$t('pages.identite.titre')" icon="fas fa-info-circle">
          <BadgesPage :page="page" />
          <dl class="grid grid-cols-[auto_1fr] gap-x-4 gap-y-2 text-sm">
            <dt class="text-base-content/70">{{ $t('pages.identite.nom') }}</dt>
            <dd class="break-words">{{ page.nomOfficiel }}</dd>
            <dt class="text-base-content/70">{{ $t('pages.identite.id') }}</dt>
            <dd>{{ page.fbPageId }}</dd>
            <dt class="text-base-content/70">{{ $t('pages.identite.ajout') }}</dt>
            <dd>{{ formatDate(page.dateCreation) }}</dd>
            <dt class="text-base-content/70">{{ $t('pages.identite.publications') }}</dt>
            <dd>{{ page.nbPublications }}</dd>
            <dt class="text-base-content/70">{{ $t('pages.identite.modeles') }}</dt>
            <dd>{{ page.nbModeles }}</dd>
          </dl>
          <AlertBanner v-if="alias.erreur.value" type="error" :message="alias.erreur.value" />
          <form class="space-y-4" @submit.prevent="renommer">
            <GenesisInput
              v-model="nom"
              :value="nom"
              :label="$t('pages.identite.alias')"
              input-id="page-alias"
              maxlength="100"
              :placeholder="page.nomOfficiel ?? ''"
            />
            <GenesisButton
              type="submit"
              class="btn-outline btn-sm"
              :is-loading="alias.enCours.value"
              :label="$t('pages.identite.renommer')"
            />
          </form>
        </SectionCard>

        <SectionCard
          :title="$t('pages.suppression.titre')"
          :subtitle="$t('compte.suppression.sousTitre')"
          icon="fas fa-trash"
          tone="error"
        >
          <p class="text-sm">
            {{
              $t('pages.suppression.texte', {
                publications: page.nbPublications,
                modeles: page.nbModeles,
              })
            }}
          </p>
          <form class="space-y-4" @submit.prevent="supprimer">
            <AlertBanner
              v-if="suppression.erreur.value"
              type="error"
              :message="suppression.erreur.value"
            />
            <GenesisInput
              v-model="confirmation"
              :value="confirmation"
              :label="$t('pages.suppression.confirmer', { nom: nomDePage(page) })"
              input-id="page-confirmation"
              autocomplete="off"
            />
            <button
              type="submit"
              class="btn btn-error"
              :disabled="confirmation.trim() !== nomDePage(page) || suppression.enCours.value"
            >
              {{ $t('pages.suppression.action') }}
            </button>
          </form>
        </SectionCard>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import SectionCard from '@/components/common/SectionCard.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import GenesisInput from '@/components/form/GenesisInput.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import BadgesPage from '@/components/page/BadgesPage.vue'
import JetonPageCard from '@/components/page/JetonPageCard.vue'
import { useChangementPage } from '@/composables/useChangementPage'
import { useFormulaireCompte } from '@/composables/useFormulaireCompte'
import { usePagesStore } from '@/stores/usePagesStore'
import { PageService } from '@/services/PageService'
import { formatDate } from '@/utils/dates'
import { nomDePage } from '@/models/PageModel'

const route = useRoute()
const router = useRouter()
const pages = usePagesStore()
const { enCours: changement, erreur: erreurChangement, changer } = useChangementPage()
const alias = useFormulaireCompte()
const suppression = useFormulaireCompte()

const page = computed(() => pages.pages.find((p) => p.id === route.params.id) ?? null)
const nom = ref('')
const confirmation = ref('')
watch(
  page,
  (p) => {
    nom.value = p?.alias ?? ''
    confirmation.value = ''
  },
  { immediate: true },
)

async function renommer() {
  const id = page.value?.id
  alias.erreur.value = null
  if (id) {
    await alias.envoyer(async () => pages.remplacer(await PageService.renommer(id, nom.value)))
  }
}

async function supprimer() {
  const id = page.value?.id
  if (!id) return
  await suppression.envoyer(async () => {
    await pages.supprimer(id)
    await router.push('/pages')
  })
}
</script>
