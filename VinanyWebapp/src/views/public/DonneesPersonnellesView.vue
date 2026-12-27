<template>
  <article class="mx-auto max-w-3xl space-y-6">
    <PageHeader
      :title="$t('donneesPersonnelles.titre')"
      :subtitle="$t('donneesPersonnelles.sousTitre')"
      icon="fas fa-info-circle"
    />
    <SectionCard
      v-for="partie in ['conservees', 'effacement', 'sauvegardes', 'facebook', 'contact']"
      :key="partie"
      :title="$t(`donneesPersonnelles.${partie}.titre`)"
    >
      <p class="text-body">{{ $t(`donneesPersonnelles.${partie}.texte`) }}</p>
    </SectionCard>
  </article>
</template>

<script setup lang="ts">
import PageHeader from '@/components/common/PageHeader.vue'
import SectionCard from '@/components/common/SectionCard.vue'
</script>
