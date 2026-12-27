<template>
  <AlertBanner v-if="retour" type="warning" :message="retour" />
  <SectionCard
    v-if="disponible"
    :title="$t('facebook.ajout.titre')"
    :subtitle="$t('facebook.ajout.sousTitre')"
    icon="fas fa-link"
  >
    <AlertBanner v-if="erreur" type="error" :message="erreur" />
    <p class="text-sm">{{ $t('facebook.ajout.texte') }}</p>
    <p class="text-small text-base-content/70">{{ $t('facebook.ajout.conditions') }}</p>
    <div>
      <GenesisButton
        class="btn-primary"
        :is-loading="enCours"
        :label="$t('facebook.ajout.action')"
        @click="connecter()"
      />
    </div>
  </SectionCard>
</template>

<script setup lang="ts">
import AlertBanner from '@/components/common/AlertBanner.vue'
import SectionCard from '@/components/common/SectionCard.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import { useFacebook } from '@/composables/useFacebook'

const { disponible, enCours, erreur, retour, connecter } = useFacebook()
</script>
