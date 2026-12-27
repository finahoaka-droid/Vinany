<template>
  <PasswordInput
    v-model="valeur"
    :value="valeur"
    :input-id="id"
    :name="id"
    :violation="violation"
    :autocomplete="nouveau ? 'new-password' : 'current-password'"
    :maxlength="MOT_DE_PASSE_MAX"
  >
    <template #label>{{ label }}</template>
  </PasswordInput>
</template>

<script setup lang="ts">
import PasswordInput from '@/components/form/PasswordInput.vue'
import { MOT_DE_PASSE_MAX } from '@/models/CompteModel'

defineProps<{ id: string; label: string; violation?: string; nouveau?: boolean }>()
const valeur = defineModel<string>({ required: true })
</script>
