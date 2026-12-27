<template>
  <SectionCard
    :title="$t('pages.jeton.titre')"
    :subtitle="$t('pages.jeton.sousTitre')"
    icon="fas fa-key"
  >
    <AlertBanner v-if="erreur" type="error" :message="erreur" />
    <AlertBanner v-else-if="succes" type="success" :message="succes" />

    <div v-if="page.acces" class="space-y-2 text-sm">
      <p>{{ $t(`pages.jeton.etats.${page.acces.etatCode}`) }}</p>
      <p v-if="page.acces.dateControle" class="text-base-content/70">
        {{ $t('pages.jeton.controle', { date: formatDate(page.acces.dateControle) }) }}
      </p>
      <div class="flex flex-wrap gap-2 pt-2">
        <button class="btn btn-outline btn-sm" :disabled="enCours" @click="verifier">
          {{ $t('pages.jeton.verifier') }}
        </button>
        <button class="btn btn-outline btn-sm" :disabled="enCours" @click="confirmerOubli = true">
          {{ $t('pages.jeton.oublier') }}
        </button>
      </div>
    </div>
    <p v-else class="text-sm">{{ $t('pages.jeton.absent') }}</p>

    <form class="space-y-4" novalidate autocomplete="off" @submit.prevent="enregistrer">
      <ChampJeton id="nouveau-jeton" v-model="jeton" :violation="violations.jeton" />
      <GenesisButton
        type="submit"
        class="btn-primary"
        :is-loading="enCours"
        :label="page.acces ? $t('pages.jeton.renouveler') : $t('pages.jeton.enregistrer')"
      />
    </form>

    <GenesisPopup
      :visible="confirmerOubli"
      :title="$t('pages.jeton.oublier')"
      @close="confirmerOubli = false"
    >
      <p class="px-4 py-2 text-sm">{{ $t('pages.jeton.oubliTexte') }}</p>
      <template #footer>
        <button class="btn btn-outline" @click="confirmerOubli = false">
          {{ $t('button.cancel') }}
        </button>
        <button class="btn btn-error" @click="oublier">{{ $t('pages.jeton.oublier') }}</button>
      </template>
    </GenesisPopup>
  </SectionCard>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import SectionCard from '@/components/common/SectionCard.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import GenesisPopup from '@/components/popup/GenesisPopup.vue'
import ChampJeton from '@/components/page/ChampJeton.vue'
import { useFormulaireCompte } from '@/composables/useFormulaireCompte'
import { usePagesStore } from '@/stores/usePagesStore'
import { PageService } from '@/services/PageService'
import { formatDate } from '@/utils/dates'
import type { PageFacebook } from '@/models/PageModel'

const props = defineProps<{ page: PageFacebook }>()

const { t } = useI18n()
const pages = usePagesStore()
const { enCours, erreur, violations, valider, requis, envoyer } = useFormulaireCompte()

const jeton = ref('')
const succes = ref<string | null>(null)
const confirmerOubli = ref(false)

async function appliquer(action: () => Promise<PageFacebook>, message: string): Promise<boolean> {
  succes.value = null
  erreur.value = null
  const reussi = await envoyer(async () => pages.remplacer(await action()))
  if (reussi) succes.value = message
  return reussi
}

async function enregistrer() {
  succes.value = null
  if (!valider({ jeton: requis(jeton.value.trim()) })) return
  const valeur = jeton.value.trim()
  const reussi = await appliquer(
    () => PageService.enregistrerJeton(props.page.id, valeur),
    t('pages.jeton.enregistre'),
  )
  if (reussi) jeton.value = ''
}

const verifier = () =>
  appliquer(() => PageService.verifier(props.page.id), t('pages.jeton.controleFait'))

async function oublier() {
  confirmerOubli.value = false
  await appliquer(() => PageService.oublierJeton(props.page.id), t('pages.jeton.oublie'))
}
</script>
