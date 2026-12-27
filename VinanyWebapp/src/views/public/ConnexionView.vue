<template>
  <FormulaireCompte
    :titre="$t('compte.connexion.titre')"
    icone="fas fa-user"
    :action="$t('compte.seConnecter')"
    :en-cours="enCours"
    :erreur="erreur"
    :information="information"
    @envoyer="connecter"
  >
    <GenesisInput
      v-model="identifiant"
      :value="identifiant"
      :label="$t('compte.identifiant')"
      input-id="identifiant"
      name="username"
      autocomplete="username"
      autocapitalize="none"
      :violation="violations.identifiant"
      mandatory
    />
    <ChampMotDePasse
      id="mot-de-passe"
      v-model="motDePasse"
      :label="$t('compte.motDePasse')"
      :violation="violations.motDePasse"
    />
    <template #suite>
      <p class="text-sm">
        {{ $t('compte.connexion.sansCompte') }}
        <router-link to="/inscription" class="font-bold underline">
          {{ $t('compte.creer') }}
        </router-link>
      </p>
      <p class="text-small text-base-content/70">{{ $t('compte.connexion.oubli') }}</p>
    </template>
  </FormulaireCompte>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import FormulaireCompte from '@/components/compte/FormulaireCompte.vue'
import ChampMotDePasse from '@/components/compte/ChampMotDePasse.vue'
import GenesisInput from '@/components/form/GenesisInput.vue'
import { useFormulaireCompte } from '@/composables/useFormulaireCompte'
import { useSessionStore } from '@/stores/useSessionStore'
import { cheminInterne } from '@/utils/navigation'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const session = useSessionStore()
const { enCours, erreur, violations, valider, requis, envoyer } = useFormulaireCompte()

const identifiant = ref('')
const motDePasse = ref('')

const information = computed(() => {
  if (session.serveurInjoignable) return t('compte.erreurs.serveur')
  return route.query.expiree ? t('compte.connexion.expiree') : null
})

async function connecter() {
  const conforme = valider({
    identifiant: requis(identifiant.value.trim()),
    motDePasse: requis(motDePasse.value),
  })
  if (!conforme) return
  const reussi = await envoyer(() => session.connecter(identifiant.value, motDePasse.value))
  motDePasse.value = ''
  if (reussi) await router.push(cheminInterne(route.query.suite))
}
</script>
