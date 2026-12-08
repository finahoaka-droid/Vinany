<template>
  <SectionCard :title="$t('simulation.content.title')" icon="fas fa-pen-nib" compact>
    <GenesisTextarea
      v-model="texte"
      rows="3"
      :label="$t('simulation.content.text')"
      :hint="$t('simulation.content.chars', { n: form.longueurMessage })"
      :placeholder="$t('simulation.content.placeholder')"
    />

    <!-- Indicateurs calculés automatiquement -->
    <div class="grid grid-cols-2 sm:grid-cols-4 gap-2">
      <MetricTile
        centered
        :label="$t('simulation.content.hashtags')"
        :value="form.nbHashtags"
        value-class="text-primary"
      />
      <MetricTile
        v-for="flag in flags"
        :key="flag.key"
        centered
        :label="flag.label"
        :value="flag.value ? $t('simulation.content.yes') : $t('simulation.content.no')"
        :value-class="flag.value ? flag.tone : 'text-base-content/40'"
      />
    </div>

    <!-- Ajustement manuel -->
    <div class="collapse collapse-arrow bg-base-200/40 rounded-lg border border-base-300">
      <input type="checkbox" />
      <div class="collapse-title text-xs font-semibold py-2">
        {{ $t('simulation.content.adjust') }}
      </div>
      <div class="collapse-content space-y-3 pt-2">
        <div class="grid grid-cols-1 gap-3 xs:grid-cols-2">
          <GenesisNumberInput
            v-model="form.nbHashtags"
            :label="$t('simulation.content.nbHashtags')"
            min="0"
          />
          <GenesisNumberInput
            v-model="form.nbTags"
            :label="$t('simulation.content.nbTags')"
            min="0"
          />
        </div>
        <div class="flex flex-wrap gap-4">
          <GenesisCheckbox
            v-model="form.contientLienExterne"
            :label="$t('simulation.content.hasLink')"
          />
          <GenesisCheckbox
            v-model="form.contientEmoji"
            :label="$t('simulation.content.hasEmoji')"
          />
          <GenesisCheckbox
            v-model="form.contientQuestion"
            :label="$t('simulation.content.hasQuestion')"
          />
        </div>
      </div>
    </div>
  </SectionCard>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import SectionCard from '@/components/common/SectionCard.vue'
import MetricTile from '@/components/common/MetricTile.vue'
import GenesisTextarea from '@/components/form/GenesisTextarea.vue'
import GenesisNumberInput from '@/components/form/GenesisNumberInput.vue'
import GenesisCheckbox from '@/components/form/GenesisCheckbox.vue'
import type { SimulationRequest } from '@/models/SimulationModel'

const form = defineModel<SimulationRequest>('form', { required: true })
const texte = defineModel<string>('texte', { required: true })

const { t } = useI18n()

const flags = computed(() => [
  {
    key: 'emoji',
    label: t('simulation.content.emoji'),
    value: form.value.contientEmoji,
    tone: 'text-success',
  },
  {
    key: 'question',
    label: t('simulation.content.question'),
    value: form.value.contientQuestion,
    tone: 'text-success',
  },
  {
    key: 'link',
    label: t('simulation.content.link'),
    value: form.value.contientLienExterne,
    tone: 'text-secondary',
  },
])
</script>
