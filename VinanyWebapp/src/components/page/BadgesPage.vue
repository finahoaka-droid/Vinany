<template>
  <span class="flex flex-wrap gap-2">
    <StatusBadge
      small
      :tone="page.typeCode === 'ENREGISTREE' ? 'success' : 'ghost'"
      :label="page.typeLibelle"
    />
    <StatusBadge
      v-if="page.acces && page.acces.etatCode !== 'PARTIEL'"
      small
      :tone="page.acces.etatCode === 'VALIDE' ? 'success' : 'warning'"
      :label="`${$t('pages.jeton.etat')} : ${page.acces.etatLibelle.toLowerCase()}`"
    />
  </span>
</template>

<script setup lang="ts">
import StatusBadge from '@/components/common/StatusBadge.vue'
import type { PageFacebook } from '@/models/PageModel'

defineProps<{ page: PageFacebook }>()
</script>
