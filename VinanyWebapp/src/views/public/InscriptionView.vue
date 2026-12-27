<template>
  <FormulaireCompte
    :titre="$t('compte.creer')"
    :sous-titre="$t('compte.inscription.sousTitre')"
    icone="fas fa-user"
    :action="$t('compte.creer')"
    :en-cours="enCours"
    :erreur="erreur"
    @envoyer="inscrire"
  >
    <GenesisInput
      v-model="identifiant"
      :value="identifiant"
      :label="$t('compte.identifiant')"
      input-id="identifiant"
      name="username"
      autocomplete="username"
      autocapitalize="none"
      maxlength="50"
      :violation="violations.identifiant"
      mandatory
    />
    <ChampMotDePasse
      id="nouveau-mot-de-passe"
      v-model="motDePasse"
      :label="$t('compte.motDePasse')"
      :violation="violations.motDePasse"
      nouveau
    />
    <ChampMotDePasse
      id="confirmation"
      v-model="confirmation"
      :label="$t('compte.confirmation')"
      :violation="violations.confirmation"
      nouveau
    />
    <p class="text-small text-base-content/70">{{ $t('compte.inscription.aide') }}</p>
    <template #suite>
      <p class="text-sm">
        {{ $t('compte.inscription.dejaCompte') }}
        <router-link to="/connexion" class="font-bold underline">
          {{ $t('compte.seConnecter') }}
        </router-link>
      </p>
    </template>
  </FormulaireCompte>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import FormulaireCompte from '@/components/compte/FormulaireCompte.vue'
import ChampMotDePasse from '@/components/compte/ChampMotDePasse.vue'
import GenesisInput from '@/components/form/GenesisInput.vue'
import { useFormulaireCompte } from '@/composables/useFormulaireCompte'
import { useSessionStore } from '@/stores/useSessionStore'

const router = useRouter()
const session = useSessionStore()
const f = useFormulaireCompte()
const { enCours, erreur, violations } = f

const identifiant = ref('')
const motDePasse = ref('')
const confirmation = ref('')

async function inscrire() {
  const conforme = f.valider({
    identifiant: f.identifiantValide(identifiant.value),
    motDePasse: f.nouveauMotDePasseValide(motDePasse.value),
    confirmation: f.confirmationValide(motDePasse.value, confirmation.value),
  })
  if (!conforme) return
  if (await f.envoyer(() => session.inscrire(identifiant.value, motDePasse.value))) {
    await router.push('/home')
  }
}
</script>
