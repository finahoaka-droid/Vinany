<template>
  <PasswordInput
    v-model="valeur"
    :value="valeur"
    :input-id="id"
    :name="id"
    :violation="violation"
    autocomplete="off"
    placeholder="EAA…"
    spellcheck="false"
  >
    <template #label>{{ $t('pages.ajout.jeton') }}</template>
  </PasswordInput>
</template>

<script setup lang="ts">
import PasswordInput from '@/components/form/PasswordInput.vue'

defineProps<{ id: string; violation?: string }>()
const valeur = defineModel<string>({ required: true })
</script>
