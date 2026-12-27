<template>
  <section class="mx-auto w-full max-w-md py-4">
    <SectionCard :title="titre" :subtitle="sousTitre" :icon="icone">
      <AlertBanner v-if="erreur" type="error" :message="erreur" />
      <AlertBanner v-else-if="information" type="info" :message="information" />
      <form class="space-y-4" novalidate @submit.prevent="$emit('envoyer')">
        <slot />
        <GenesisButton
          type="submit"
          class="btn-primary w-full"
          :is-loading="enCours"
          :aria-label="action"
          :label="action"
        />
      </form>
      <slot name="suite" />
    </SectionCard>
  </section>
</template>

<script setup lang="ts">
import SectionCard from '@/components/common/SectionCard.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'

defineProps<{
  titre: string
  sousTitre?: string
  icone: string
  action: string
  enCours: boolean
  erreur: string | null
  information?: string | null
}>()

defineEmits<{ envoyer: [] }>()
</script>
