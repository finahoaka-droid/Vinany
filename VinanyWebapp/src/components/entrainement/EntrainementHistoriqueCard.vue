<template>
  <SectionCard
    :title="$t('entrainement.historique.title')"
    icon="fas fa-clock-rotate-left"
    tone="secondary"
  >
    <ul class="divide-y divide-base-300">
      <li
        v-for="e in entrainements"
        :key="e.executionId ?? ''"
        class="flex flex-wrap items-center justify-between gap-3 py-3"
      >
        <div class="min-w-0 space-y-1">
          <div class="flex flex-wrap items-center gap-2 text-sm font-semibold">
            {{ e.dateCreation ? formatDate(e.dateCreation) : '' }}
            <StatusBadge small :tone="tons[e.etat ?? ''] ?? 'ghost'" :label="libelleEtat(e.etat)" />
          </div>
          <p class="text-xs text-base-content/70">{{ e.message }}</p>
        </div>
        <GenesisButton
          v-if="e.resultat"
          class="btn-ghost btn-sm"
          icon="fas fa-eye"
          :disabled="e.executionId === affiche"
          :label="
            e.executionId === affiche
              ? $t('entrainement.historique.affiche')
              : $t('entrainement.historique.voir')
          "
          @click="emit('voir', e)"
        />
      </li>
    </ul>
  </SectionCard>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import SectionCard from '@/components/common/SectionCard.vue'
import StatusBadge from '@/components/common/StatusBadge.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import type { EntrainementProgression } from '@/models/EntrainementModel'
import type { Tone } from '@/utils/tone'
import { formatDate } from '@/utils/dates'

defineProps<{ entrainements: EntrainementProgression[]; affiche: string | null }>()
const emit = defineEmits<{ (e: 'voir', entrainement: EntrainementProgression): void }>()

const { t, te } = useI18n()
const tons: Record<string, Tone> = { TERMINE: 'success', PARTIEL: 'warning', ERREUR: 'error' }

function libelleEtat(etat: string | null): string {
  const cle = `entrainement.etats.${etat}`
  return te(cle) ? t(cle) : (etat ?? '')
}
</script>
