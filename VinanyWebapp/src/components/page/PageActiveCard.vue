<template>
  <SectionCard :title="$t('pages.active')" icon="fas fa-flag">
    <div class="flex flex-wrap items-center justify-between gap-4">
      <div class="min-w-0 space-y-2">
        <p class="break-words text-h5">{{ pages.libelle(page) }}</p>
        <BadgesPage :page="page" />
      </div>
      <router-link :to="{ name: 'page', params: { id: page.id } }" class="btn btn-outline btn-sm">
        {{ page.acces ? $t('pages.jeton.gerer') : $t('pages.jeton.enregistrer') }}
      </router-link>
    </div>
    <p v-if="!page.acces" class="text-sm">{{ $t('pages.jeton.requisPourCollecte') }}</p>
  </SectionCard>
</template>

<script setup lang="ts">
import SectionCard from '@/components/common/SectionCard.vue'
import BadgesPage from '@/components/page/BadgesPage.vue'
import { usePagesStore } from '@/stores/usePagesStore'
import type { PageFacebook } from '@/models/PageModel'

defineProps<{ page: PageFacebook }>()
const pages = usePagesStore()
</script>
