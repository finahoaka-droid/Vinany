<template>
  <SectionCard
    :title="$t('collecte.config.title')"
    :subtitle="$t('collecte.config.hint')"
    icon="fas fa-key"
  >
    <!-- Configuration actuelle -->
    <p v-if="info?.configuree" class="mb-4 text-sm">
      {{ $t('collecte.config.current') }}
      <strong>{{ info.nomPage || info.pageId }}</strong>
      <span v-if="info.nomPage"></span>
      <!-- · {{ $t('collecte.config.token') }} <code>{{ info.tokenApercu }}</code> -->
      <span v-if="info.source === 'ENVIRONNEMENT'"> · {{ $t('collecte.config.fromEnv') }}</span>
      <span v-else-if="info.dateModification">
        · {{ $t('collecte.config.updated') }} {{ formatDate(info.dateModification) }}
      </span>
    </p>
    <p v-else-if="info" class="mb-4 text-sm">{{ $t('collecte.config.none') }}</p>

    <AlertBanner v-if="erreur" type="error" :message="erreur" class="mb-4" />
    <AlertBanner v-else-if="succes" type="success" :message="succes" class="mb-4" />

    <form @submit.prevent="enregistrer" class="space-y-4" autocomplete="off">
      <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <GenesisInput
          :label="$t('collecte.config.pageId')"
          type="text"
          inputmode="numeric"
          v-model="pageId"
          :value="pageId"
          :disabled="disabled || isEnregistrement"
          placeholder="222222222222"
          mandatory
          required
        />
        <GenesisInput
          :label="$t('collecte.config.accessToken')"
          type="password"
          v-model="accessToken"
          :value="accessToken"
          :disabled="disabled || isEnregistrement"
          :placeholder="info?.configuree ? $t('collecte.config.keepHint') : 'EAA…'"
          autocomplete="new-password"
          required
        />
      </div>

      <GenesisButton
        type="submit"
        class="btn-outline w-full sm:w-auto"
        :disabled="disabled || isEnregistrement"
        :is-loading="isEnregistrement"
        :icon="isEnregistrement ? undefined : 'fas fa-floppy-disk'"
        :label="isEnregistrement ? $t('collecte.config.checking') : $t('collecte.config.save')"
      />
    </form>
  </SectionCard>
</template>

<script setup lang="ts">
import SectionCard from '@/components/common/SectionCard.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import GenesisInput from '@/components/form/GenesisInput.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import { useConfigurationFacebook } from '@/composables/useConfigurationFacebook'

defineProps<{
  /** Vrai pendant une collecte : on ne change pas de page en cours de route. */
  disabled: boolean
}>()

const emit = defineEmits<{
  (e: 'saved'): void
}>()

const { info, pageId, accessToken, isEnregistrement, erreur, succes, enregistrer } =
  useConfigurationFacebook(() => emit('saved'))

function formatDate(iso: string): string {
  const d = new Date(iso)
  return isNaN(d.getTime()) ? iso : d.toLocaleString('fr-FR')
}
</script>
