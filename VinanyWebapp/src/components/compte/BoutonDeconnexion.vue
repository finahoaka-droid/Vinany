<template>
  <button
    type="button"
    :disabled="enCours"
    :aria-describedby="erreur ? idErreur : undefined"
    @click="deconnecter"
  >
    <font-awesome-icon icon="fas fa-arrow-right-from-bracket" />
    {{ $t('compte.seDeconnecter') }}
    <span v-if="erreur" :id="idErreur" class="text-error" role="alert">{{ erreur }}</span>
  </button>
</template>

<script setup lang="ts">
import { ref, useId } from 'vue'
import { useI18n } from 'vue-i18n'
import { useSessionStore } from '@/stores/useSessionStore'

const { t } = useI18n()
const session = useSessionStore()
const enCours = ref(false)
const erreur = ref<string | null>(null)
const idErreur = useId()

async function deconnecter() {
  enCours.value = true
  erreur.value = null
  try {
    await session.deconnecter()
  } catch {
    erreur.value = t('compte.erreurs.deconnexion')
  } finally {
    enCours.value = false
  }
}
</script>
