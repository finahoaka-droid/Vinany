<template>
  <div class="space-y-6">
    <PageHeader :title="$t('pages.titre')" :subtitle="$t('pages.sousTitre')" icon="fas fa-flag" />
    <AlertBanner v-if="erreur" type="error" :message="erreur" />

    <ul v-if="pages.pages.length" class="grid gap-4 md:grid-cols-2">
      <li
        v-for="page in pages.pages"
        :key="page.id"
        class="card border bg-base-100"
        :class="page.id === pages.active?.id ? 'border-primary' : 'border-base-300'"
      >
        <div class="card-body gap-4 p-5 sm:p-6">
          <div>
            <h2 class="break-words text-h5">{{ nomDePage(page) }}</h2>
            <p class="text-small text-base-content/70">
              {{ page.alias ? `${page.nomOfficiel} · ` : '' }}{{ page.fbPageId }}
            </p>
          </div>
          <BadgesPage :page="page" />
          <div class="mt-auto flex flex-wrap items-center gap-2">
            <StatusBadge
              v-if="page.id === pages.active?.id"
              tone="primary"
              :label="$t('pages.active')"
            />
            <button
              v-else
              class="btn btn-primary btn-sm"
              :disabled="enCours"
              @click="changer(page.id)"
            >
              {{ $t('pages.utiliser') }}
            </button>
            <router-link
              :to="{ name: 'page', params: { id: page.id } }"
              class="btn btn-outline btn-sm"
            >
              {{ $t('pages.ouvrir') }}
            </router-link>
          </div>
        </div>
      </li>
    </ul>

    <AjoutFacebookCard />
    <AjoutPageForm />
  </div>
</template>

<script setup lang="ts">
import PageHeader from '@/components/common/PageHeader.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import StatusBadge from '@/components/common/StatusBadge.vue'
import AjoutFacebookCard from '@/components/page/AjoutFacebookCard.vue'
import AjoutPageForm from '@/components/page/AjoutPageForm.vue'
import BadgesPage from '@/components/page/BadgesPage.vue'
import { useChangementPage } from '@/composables/useChangementPage'
import { usePagesStore } from '@/stores/usePagesStore'
import { nomDePage } from '@/models/PageModel'

const pages = usePagesStore()
const { enCours, erreur, changer } = useChangementPage()
</script>
