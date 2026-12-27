<template>
  <SectionCard
    :title="$t('collecte.rapide.titre')"
    :subtitle="$t('collecte.rapide.sousTitre')"
    icon="fas fa-bolt"
  >
    <AlertBanner v-if="erreur" type="error" :message="erreur" />
    <form class="space-y-4" novalidate autocomplete="off" @submit.prevent="lancer">
      <div class="grid gap-4 sm:grid-cols-2">
        <GenesisInput
          v-model="pageId"
          :value="pageId"
          :label="$t('pages.ajout.identifiant')"
          input-id="rapide-page"
          :violation="violations.pageId"
          inputmode="numeric"
          placeholder="222222222222"
          mandatory
        />
        <ChampJeton id="rapide-jeton" v-model="jeton" :violation="violations.jeton" />
        <GenesisInput
          v-model="since"
          :value="since"
          :label="$t('collecte.since')"
          input-id="rapide-debut"
          :violation="violations.since"
          type="date"
          mandatory
        />
        <GenesisInput
          v-model="until"
          :value="until"
          :label="$t('collecte.until')"
          input-id="rapide-fin"
          :violation="violations.until"
          type="date"
          mandatory
        />
      </div>
      <label class="flex items-start gap-3 text-sm">
        <input v-model="enregistrer" type="checkbox" class="checkbox checkbox-sm mt-0.5" />
        <span>
          {{ $t('collecte.rapide.enregistrer') }}
          <span class="block text-base-content/70">
            {{ $t(enregistrer ? 'collecte.rapide.conserve' : 'collecte.rapide.oublie') }}
          </span>
        </span>
      </label>
      <GenesisButton
        type="submit"
        class="btn-primary"
        :disabled="enCours"
        :is-loading="enCours"
        :label="$t('collecte.start')"
      />
    </form>
  </SectionCard>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import SectionCard from '@/components/common/SectionCard.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import GenesisInput from '@/components/form/GenesisInput.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import ChampJeton from '@/components/page/ChampJeton.vue'
import { useFormulaireCompte } from '@/composables/useFormulaireCompte'
import { CollecteService } from '@/services/CollecteService'
import { usePagesStore } from '@/stores/usePagesStore'
import { PAGE_ID_VALIDE } from '@/models/PageModel'

const props = defineProps<{ fbPageId?: string }>()

const { t } = useI18n()
const pages = usePagesStore()
const { enCours, erreur, violations, valider, requis, envoyer } = useFormulaireCompte()

const jour = (date: Date) => date.toISOString().slice(0, 10)
const pageId = ref(props.fbPageId ?? '')
const jeton = ref('')
const since = ref(jour(new Date(Date.now() - 365 * 24 * 60 * 60 * 1000)))
const until = ref(jour(new Date()))
const enregistrer = ref(false)

async function lancer() {
  const id = pageId.value.trim()
  const conforme = valider({
    pageId: PAGE_ID_VALIDE.test(id) ? undefined : t('pages.ajout.identifiantInvalide'),
    jeton: requis(jeton.value.trim()),
    since: requis(since.value),
    until:
      requis(until.value) ??
      (since.value > until.value ? t('collecte.rapide.periodeInvalide') : undefined),
  })
  if (!conforme) return
  await envoyer(async () => {
    const { rattachementId } = await CollecteService.lancerCollecteRapide({
      pageId: id,
      accessToken: jeton.value.trim(),
      since: since.value,
      until: until.value,
      enregistrer: enregistrer.value,
    })
    jeton.value = ''
    // Le rechargement ouvre la page collectée et affiche sa progression.
    await pages.choisir(rattachementId, '/collecte')
  })
}
</script>
