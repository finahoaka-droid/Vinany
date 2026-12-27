<template>
  <SectionCard
    :title="$t('versions.title')"
    :subtitle="$t('versions.subtitle')"
    icon="fas fa-layer-group"
    tone="secondary"
  >
    <AlertBanner v-if="echec" type="warning" :message="$t('versions.echec')">
      <template #actions>
        <GenesisButton
          type="button"
          class="btn-sm btn-outline"
          :label="$t('versions.recharger')"
          @click="emit('recharger')"
        />
      </template>
    </AlertBanner>

    <div class="grid grid-cols-1 gap-4 xl:grid-cols-3">
      <div v-for="cible in CIBLES_MODELE" :key="cible" class="min-w-0 space-y-2">
        <label class="label font-medium" :for="`version-${cible}`">
          {{ $t(`versions.cibles.${cible}`) }}
        </label>
        <select
          :id="`version-${cible}`"
          class="select w-full text-sm"
          :disabled="enChargement || parCible[cible].length === 0"
          :value="choix[cible] ?? ''"
          @change="changer(cible, $event)"
        >
          <option value="">
            {{ parCible[cible].length ? $t('versions.dernier') : $t('versions.aucune') }}
          </option>
          <option v-for="v in parCible[cible]" :key="v.id" :value="v.id" :disabled="!v.utilisable">
            {{ titre(v) }}
          </option>
        </select>
        <p v-if="retenue(cible)" class="text-xs text-base-content/70">
          {{ $t('versions.utilisee', { id: retenue(cible)!.id, resume: resume(retenue(cible)!) }) }}
        </p>
        <button
          v-if="choix[cible] !== null"
          type="button"
          class="link text-xs"
          @click="emit('choisir', cible, null)"
        >
          {{ $t('versions.revenir') }}
        </button>
      </div>
    </div>
  </SectionCard>
</template>

<script setup lang="ts">
import SectionCard from '@/components/common/SectionCard.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import { useLibelleVersion } from '@/composables/useLibelleVersion'
import { CIBLES_MODELE, type CibleModele, type VersionModele } from '@/models/VersionModele'

const props = defineProps<{
  parCible: Record<CibleModele, VersionModele[]>
  choix: Record<CibleModele, number | null>
  enChargement: boolean
  echec: boolean
}>()

const emit = defineEmits<{
  (e: 'choisir', cible: CibleModele, id: number | null): void
  (e: 'recharger'): void
}>()

const { titre, resume } = useLibelleVersion()

/** Version qui servira à la prochaine prédiction. */
function retenue(cible: CibleModele): VersionModele | undefined {
  const id = props.choix[cible]
  return id === null ? props.parCible[cible][0] : props.parCible[cible].find((v) => v.id === id)
}

function changer(cible: CibleModele, evenement: Event) {
  const valeur = (evenement.target as HTMLSelectElement).value
  emit('choisir', cible, valeur === '' ? null : Number(valeur))
}
</script>
