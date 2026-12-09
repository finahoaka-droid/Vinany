<template>
  <SectionCard
    :title="$t('collecte.period.title')"
    :subtitle="$t('collecte.period.hint')"
    icon="fas fa-calendar-days"
  >
    <form @submit.prevent="emit('submit')" class="space-y-4">
      <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <GenesisInput
          :label="$t('collecte.since')"
          type="date"
          v-model="since"
          :value="since"
          :disabled="disabled"
          mandatory
          required
        />
        <GenesisInput
          :label="$t('collecte.until')"
          type="date"
          v-model="until"
          :value="until"
          :disabled="disabled"
          mandatory
          required
        />
      </div>

      <!-- Préréglages de période
      <div class="flex flex-wrap gap-2">
        <GenesisButton
          type="button"
          class="btn-xs btn-outline"
          :disabled="disabled"
          :label="$t('collecte.period.last30')"
          @click="emit('preset', 30)"
        />
        <GenesisButton
          type="button"
          class="btn-xs btn-outline"
          :disabled="disabled"
          :label="$t('collecte.period.last90')"
          @click="emit('preset', 90)"
        />
        <GenesisButton
          type="button"
          class="btn-xs btn-outline"
          :disabled="disabled"
          :label="$t('collecte.period.lastYear')"
          @click="emit('preset', 365)"
        />
        <GenesisButton
          type="button"
          class="btn-xs btn-ghost"
          :disabled="disabled"
          :label="$t('collecte.period.default')"
          @click="emit('presetDefault')"
        />
      </div> -->

      <div class="pt-2 space-y-2">
        <GenesisButton
          type="submit"
          class="btn-primary w-full shadow-md sm:w-auto"
          :disabled="disabled"
          :icon="disabled ? undefined : 'fas fa-cloud-arrow-down'"
          :is-loading="disabled"
          :label="disabled ? $t('collecte.inProgress') : $t('collecte.start')"
        />
        <!-- <GenesisButton
          type="button"
          class="btn-outline btn-sm w-full"
          icon="fas fa-plug"
          :is-loading="isTestingConnexion"
          :label="$t('collecte.testConnexion')"
          @click="emit('testConnexion')"
        /> -->
      </div>
    </form>
  </SectionCard>
</template>

<script setup lang="ts">
import SectionCard from '@/components/common/SectionCard.vue'
import GenesisInput from '@/components/form/GenesisInput.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'

defineProps<{
  disabled: boolean
  isTestingConnexion: boolean
}>()

const since = defineModel<string>('since', { required: true })
const until = defineModel<string>('until', { required: true })

const emit = defineEmits<{
  (e: 'submit'): void
  (e: 'preset', days: number): void
  (e: 'presetDefault'): void
  (e: 'testConnexion'): void
}>()
</script>
