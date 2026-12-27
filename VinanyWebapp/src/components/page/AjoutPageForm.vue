<template>
  <SectionCard
    :title="$t('pages.ajout.titre')"
    :subtitle="$t('pages.ajout.sousTitre')"
    icon="fas fa-plus"
  >
    <AlertBanner v-if="erreur" type="error" :message="erreur" />
    <form class="space-y-4" novalidate autocomplete="off" @submit.prevent="ajouter">
      <div class="grid gap-4 sm:grid-cols-2">
        <GenesisInput
          v-model="pageId"
          :value="pageId"
          :label="$t('pages.ajout.identifiant')"
          input-id="page-id"
          :violation="violations.pageId"
          inputmode="numeric"
          placeholder="222222222222"
          mandatory
        />
        <ChampJeton id="page-jeton" v-model="jeton" :violation="violations.jeton" />
      </div>
      <p class="text-small text-base-content/70">{{ $t('pages.ajout.aide') }}</p>
      <GenesisButton
        type="submit"
        class="btn-primary"
        :is-loading="enCours"
        :label="$t('pages.ajout.action')"
      />
    </form>
  </SectionCard>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import SectionCard from '@/components/common/SectionCard.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import GenesisInput from '@/components/form/GenesisInput.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import ChampJeton from '@/components/page/ChampJeton.vue'
import { useFormulaireCompte } from '@/composables/useFormulaireCompte'
import { usePagesStore } from '@/stores/usePagesStore'
import { PAGE_ID_VALIDE } from '@/models/PageModel'

const { t } = useI18n()
const router = useRouter()
const pages = usePagesStore()
const { enCours, erreur, violations, valider, requis, envoyer } = useFormulaireCompte()

const pageId = ref('')
const jeton = ref('')

async function ajouter() {
  const id = pageId.value.trim()
  const conforme = valider({
    pageId: PAGE_ID_VALIDE.test(id) ? undefined : t('pages.ajout.identifiantInvalide'),
    jeton: requis(jeton.value.trim()),
  })
  if (!conforme) return
  await envoyer(async () => {
    const page = await pages.ajouter(id, jeton.value.trim())
    await router.push({ name: 'page', params: { id: page.id } })
  })
}
</script>
