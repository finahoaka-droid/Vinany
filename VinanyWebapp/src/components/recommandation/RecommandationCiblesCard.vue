<template>
  <!-- Sélection des classes cibles voulues -->
  <SectionCard
    :title="$t('recommandation.ciblesTitle')"
    :subtitle="$t('recommandation.ciblesHint')"
    icon="fas fa-bullseye"
    tone="primary"
  >
    <div class="grid grid-cols-1 items-end gap-4 sm:grid-cols-3">
      <GenesisSelect
        v-for="c in champs"
        :key="c.cible"
        :label="c.label"
        :model-value="cibles[c.cible] ?? ''"
        :options="c.options"
        :placeholder="$t('recommandation.ignorer')"
        allow-empty
        @update:model-value="(v) => (cibles[c.cible] = v == null ? '' : String(v))"
      />
    </div>
  </SectionCard>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import SectionCard from '@/components/common/SectionCard.vue'
import GenesisSelect from '@/components/form/GenesisSelect.vue'
import type { SelectOption } from '@/models/SelectOption'
import { libelleClasse, ordonnerClasses, ORDRE_CLASSES } from '@/utils/classes'

const props = defineProps<{
  cibles: Record<string, string>
  classesDisponibles?: Record<string, string[]>
  /** Ce que contient chaque classe, par cible : { reactions_classe: { faible: "0 à 16 réactions" } } */
  descriptions?: Record<string, Record<string, string>>
}>()

/** « Faible (0 à 16 réactions) » : nom de la classe et, si le modèle la fournit, sa tranche. */
function etiquette(cible: string, classe: string): string {
  const description = props.descriptions?.[cible]?.[classe]
  return description ? `${libelleClasse(classe)} (${description})` : libelleClasse(classe)
}

const commentairesClasses = computed(() =>
  props.classesDisponibles?.commentaires_classe?.length
    ? ordonnerClasses(props.classesDisponibles.commentaires_classe)
    : ORDRE_CLASSES,
)

// Classes issues des derniers modèles entraînés (ou valeurs par défaut si non chargées)
const reactionsClasses = computed(() =>
  props.classesDisponibles?.reactions_classe?.length
    ? ordonnerClasses(props.classesDisponibles.reactions_classe)
    : ORDRE_CLASSES,
)
const vuesClasses = computed(() =>
  props.classesDisponibles?.vues_classe?.length
    ? ordonnerClasses(props.classesDisponibles.vues_classe)
    : ORDRE_CLASSES,
)

const { t } = useI18n()

/** Les trois listes déroulantes : réactions, commentaires, vues */
const champs = computed(() =>
  [
    {
      cible: 'reactions_classe',
      label: t('recommandation.reactions'),
      classes: reactionsClasses.value,
    },
    {
      cible: 'commentaires_classe',
      label: t('recommandation.commentaires'),
      classes: commentairesClasses.value,
    },
    { cible: 'vues_classe', label: t('recommandation.vues'), classes: vuesClasses.value },
  ].map((c) => ({
    cible: c.cible,
    label: c.label,
    options: c.classes.map((k) => ({ value: k, label: etiquette(c.cible, k) }) as SelectOption),
  })),
)
</script>
