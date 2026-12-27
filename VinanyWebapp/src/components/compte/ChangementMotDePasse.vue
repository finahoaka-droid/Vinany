<template>
  <div class="space-y-4">
    <ChampMotDePasse
      id="ancien-mot-de-passe"
      v-model="ancien"
      :label="provisoire ? $t('compte.motDePasseProvisoire') : $t('compte.motDePasseActuel')"
      :violation="violations.ancien"
    />
    <ChampMotDePasse
      id="nouveau-mot-de-passe"
      v-model="nouveau"
      :label="$t('compte.nouveauMotDePasse')"
      :violation="violations.nouveau"
      nouveau
    />
    <ChampMotDePasse
      id="confirmation"
      v-model="confirmation"
      :label="$t('compte.confirmation')"
      :violation="violations.confirmation"
      nouveau
    />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import ChampMotDePasse from '@/components/compte/ChampMotDePasse.vue'
import { useFormulaireCompte } from '@/composables/useFormulaireCompte'
import { useSessionStore } from '@/stores/useSessionStore'

defineProps<{ provisoire?: boolean }>()

const session = useSessionStore()
const f = useFormulaireCompte()
const { enCours, erreur, violations } = f

const ancien = ref('')
const nouveau = ref('')
const confirmation = ref('')

async function changer(): Promise<boolean> {
  const conforme = f.valider({
    ancien: f.requis(ancien.value),
    nouveau: f.nouveauMotDePasseValide(nouveau.value),
    confirmation: f.confirmationValide(nouveau.value, confirmation.value),
  })
  if (!conforme) return false
  const reussi = await f.envoyer(() => session.changerMotDePasse(ancien.value, nouveau.value))
  if (reussi) ancien.value = nouveau.value = confirmation.value = ''
  return reussi
}

defineExpose({ changer, enCours, erreur })
</script>
