<template>
  <span class="flex flex-wrap gap-2">
    <StatusBadge
      small
      :tone="page.typeCode === 'ENREGISTREE' ? 'success' : 'ghost'"
      :label="page.typeLibelle"
    />
    <StatusBadge
      v-if="page.acces && !['PARTIEL', 'VALIDE'].includes(page.acces.etatCode)"
      small
      tone="warning"
      :label="`${$t('pages.jeton.etat')} : ${page.acces.etatLibelle.toLowerCase()}`"
    />
    <StatusBadge
      v-else-if="page.acces && echeanceProche(page.acces)"
      small
      tone="warning"
      :label="$t('pages.jeton.bientot')"
    />
  </span>
</template>

<script setup lang="ts">
import StatusBadge from '@/components/common/StatusBadge.vue'
import { echeanceProche, type PageFacebook } from '@/models/PageModel'

defineProps<{ page: PageFacebook }>()
</script>
