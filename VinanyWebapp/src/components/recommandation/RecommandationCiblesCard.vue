<template>
  <!-- Sélection des classes cibles voulues -->
  <SectionCard
    :title="$t('recommandation.ciblesTitle')"
    :subtitle="$t('recommandation.ciblesHint')"
    icon="fas fa-bullseye"
    tone="primary"
  >
    <AlertBanner
      v-if="illisible"
      type="warning"
      :message="$t('recommandation.objectifsIllisibles')"
    >
      <template #actions>
        <GenesisButton
          class="btn-sm btn-outline"
          :label="$t('versions.recharger')"
          @click="emit('recharger')"
        />
      </template>
    </AlertBanner>

    <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
      <div v-for="cible in CIBLES_MODELE" :key="cible" class="form-control min-w-0">
        <label class="label" :for="`objectif-${cible}`">
          <span class="label-text font-medium">{{ $t(libelles[cible]) }}</span>
        </label>
        <select
          :id="`objectif-${cible}`"
          :value="cibles[cible]"
          class="select select-bordered select-sm w-full"
          :disabled="classes(cible).length === 0"
          @change="emit('choisir', cible, ($event.target as HTMLSelectElement).value)"
        >
          <option value="">{{ $t('recommandation.ignorer') }}</option>
          <option v-for="c in classes(cible)" :key="c" :value="c">
            {{ etiquette(cible, c) }}
          </option>
        </select>
        <p v-if="objectifs[cible]" class="mt-1 text-xs text-base-content/70">
          {{ objectifs[cible]!.modele ? resume(objectifs[cible]!.modele!) : $t('versions.aucune') }}
        </p>
      </div>
    </div>
  </SectionCard>
</template>

<script setup lang="ts">
import AlertBanner from '@/components/common/AlertBanner.vue'
import SectionCard from '@/components/common/SectionCard.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import { useLibelleVersion } from '@/composables/useLibelleVersion'
import { CIBLES_MODELE } from '@/models/VersionModele'
import type { ObjectifCible } from '@/models/RecommandationModel'
import { libelleClasse, ordonnerClasses } from '@/utils/classes'

const props = defineProps<{
  cibles: Record<string, string>
  /** Classes du dernier modèle de chaque cible, avec leur tranche. */
  objectifs: Record<string, ObjectifCible>
  illisible: boolean
}>()
const emit = defineEmits<{
  (e: 'choisir', cible: string, classe: string): void
  (e: 'recharger'): void
}>()

const { resume } = useLibelleVersion()

const libelles: Record<string, string> = {
  reactions_classe: 'recommandation.reactions',
  commentaires_classe: 'recommandation.commentaires',
  vues_classe: 'recommandation.vues',
}

function classes(cible: string): string[] {
  return ordonnerClasses(props.objectifs[cible]?.classes ?? [])
}

/** « Faible (0 à 16 réactions) » : nom de la classe et, si le modèle la fournit, sa tranche. */
function etiquette(cible: string, classe: string): string {
  const description = props.objectifs[cible]?.descriptions[classe]
  return description ? `${libelleClasse(classe)} (${description})` : libelleClasse(classe)
}
</script>
