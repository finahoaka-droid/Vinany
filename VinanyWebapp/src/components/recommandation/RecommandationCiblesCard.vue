<template>
  <!-- Sélection des classes cibles voulues -->
  <SectionCard
    :title="$t('recommandation.ciblesTitle')"
    :subtitle="$t('recommandation.ciblesHint')"
    icon="fas fa-bullseye"
    tone="primary"
  >
    <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
      <!-- Réactions -->
      <div class="form-control">
        <label class="label"
          ><span class="label-text font-medium">{{ $t('recommandation.reactions') }}</span></label
        >
        <select v-model="cibles.reactions_classe" class="select select-bordered select-sm">
          <option value="">{{ $t('recommandation.ignorer') }}</option>
          <option v-for="c in reactionsClasses" :key="c" :value="c">
            {{ etiquette('reactions_classe', c) }}
          </option>
        </select>
      </div>

      <!-- Commentaires -->
      <div class="form-control">
        <label class="label"
          ><span class="label-text font-medium">{{
            $t('recommandation.commentaires')
          }}</span></label
        >
        <select v-model="cibles.commentaires_classe" class="select select-bordered select-sm">
          <option value="">{{ $t('recommandation.ignorer') }}</option>
          <option v-for="c in commentairesClasses" :key="c" :value="c">
            {{ etiquette('commentaires_classe', c) }}
          </option>
        </select>
      </div>

      <!-- Vues -->
      <div class="form-control">
        <label class="label"
          ><span class="label-text font-medium">{{ $t('recommandation.vues') }}</span></label
        >
        <select v-model="cibles.vues_classe" class="select select-bordered select-sm">
          <option value="">{{ $t('recommandation.ignorer') }}</option>
          <option v-for="c in vuesClasses" :key="c" :value="c">
            {{ etiquette('vues_classe', c) }}
          </option>
        </select>
      </div>
    </div>
  </SectionCard>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import SectionCard from '@/components/common/SectionCard.vue'
import { libelleClasse, ordonnerClasses } from '@/utils/classes'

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
    : ['faible', 'eleve'],
)

// Classes issues des derniers modèles entraînés (ou valeurs par défaut si non chargées)
const reactionsClasses = computed(() =>
  props.classesDisponibles?.reactions_classe?.length
    ? ordonnerClasses(props.classesDisponibles.reactions_classe)
    : ['faible', 'eleve'],
)
const vuesClasses = computed(() =>
  props.classesDisponibles?.vues_classe?.length
    ? ordonnerClasses(props.classesDisponibles.vues_classe)
    : ['faible', 'moyen', 'eleve'],
)
</script>
