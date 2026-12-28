<template>
  <SectionCard :title="$t('simulation.planning.title')" icon="fas fa-clock" tone="accent" compact>
    <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
      <GenesisSelect
        v-model="form.jourSemaine"
        :label="$t('simulation.planning.day')"
        :options="dayOptions"
      />
      <GenesisRange
        v-model="form.heurePublication"
        :label="$t('simulation.planning.hour')"
        :min="0"
        :max="23"
        unit="h"
      />
    </div>

    <div class="grid grid-cols-1 items-end gap-3 sm:grid-cols-3">
      <GenesisNumberInput
        v-model="form.joursDepuisDernierPost"
        :label="$t('simulation.planning.daysSinceLast')"
        min="0"
      />
      <GenesisNumberInput
        v-model="form.nbPosts7j"
        :label="$t('simulation.planning.posts7')"
        min="0"
      />
      <GenesisNumberInput
        v-model="form.nbPosts30j"
        :label="$t('simulation.planning.posts30')"
        min="0"
      />
    </div>
  </SectionCard>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import SectionCard from '@/components/common/SectionCard.vue'
import GenesisSelect from '@/components/form/GenesisSelect.vue'
import GenesisRange from '@/components/form/GenesisRange.vue'
import GenesisNumberInput from '@/components/form/GenesisNumberInput.vue'
import type { SimulationRequest } from '@/models/SimulationModel'
import type { SelectOption } from '@/models/SelectOption'

const form = defineModel<SimulationRequest>('form', { required: true })
const { t } = useI18n()

const dayOptions = computed<SelectOption[]>(() =>
  ['lundi', 'mardi', 'mercredi', 'jeudi', 'vendredi', 'samedi', 'dimanche'].map((d) => ({
    value: d,
    label: t('simulation.planning.days.' + d),
  })),
)
</script>
