<template>
  <FormulaireCompte
    :titre="$t('compte.provisoire.titre')"
    :sous-titre="$t('compte.provisoire.sousTitre')"
    icone="fas fa-user"
    :action="$t('compte.changer')"
    :en-cours="champs?.enCours ?? false"
    :erreur="champs?.erreur ?? null"
    @envoyer="changer"
  >
    <ChangementMotDePasse ref="champs" provisoire />
    <template #suite>
      <BoutonDeconnexion class="btn btn-ghost btn-sm" />
    </template>
  </FormulaireCompte>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import FormulaireCompte from '@/components/compte/FormulaireCompte.vue'
import ChangementMotDePasse from '@/components/compte/ChangementMotDePasse.vue'
import BoutonDeconnexion from '@/components/compte/BoutonDeconnexion.vue'

const router = useRouter()
const champs = ref<InstanceType<typeof ChangementMotDePasse> | null>(null)

async function changer() {
  if (await champs.value?.changer()) await router.push('/home')
}
</script>
