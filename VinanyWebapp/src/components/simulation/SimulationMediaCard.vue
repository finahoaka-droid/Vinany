<template>
  <SectionCard
    :title="$t('simulation.media.title')"
    icon="fas fa-photo-film"
    tone="secondary"
    compact
  >
    <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
      <GenesisSelect
        v-model="form.typePost"
        :label="$t('simulation.media.typePost')"
        :options="typeOptions"
      />
      <GenesisSelect
        v-if="form.typePost === 'photo'"
        v-model="form.ratioImage"
        :label="$t('simulation.media.ratio')"
        :options="ratioOptions"
      />
      <GenesisNumberInput
        v-if="form.typePost === 'album'"
        v-model="form.nbPhotosAlbum"
        :label="$t('simulation.media.nbPhotos')"
        min="2"
        max="50"
      />
    </div>

    <div v-if="form.typePost === 'video'" class="grid grid-cols-1 gap-4 xs:grid-cols-2">
      <GenesisDurationInput
        v-model="form.dureeVideo"
        :label="$t('simulation.media.videoDuration')"
      />
      <GenesisNumberInput
        v-model="form.longueurTitreVideo"
        :label="$t('simulation.media.videoTitleLength')"
        min="0"
      />
    </div>
    <div class="flex flex-wrap gap-4">
      <GenesisCheckbox
        v-if="form.typePost === 'video'"
        v-model="form.reel"
        :label="$t('simulation.media.reel')"
      />
      <GenesisCheckbox v-model="form.sponsorisee" :label="$t('simulation.media.sponsored')" />
    </div>
  </SectionCard>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import SectionCard from '@/components/common/SectionCard.vue'
import GenesisSelect from '@/components/form/GenesisSelect.vue'
import GenesisNumberInput from '@/components/form/GenesisNumberInput.vue'
import GenesisDurationInput from '@/components/form/GenesisDurationInput.vue'
import GenesisCheckbox from '@/components/form/GenesisCheckbox.vue'
import type { SimulationRequest } from '@/models/SimulationModel'
import type { SelectOption } from '@/models/SelectOption'

const form = defineModel<SimulationRequest>('form', { required: true })
const { t } = useI18n()

const typeOptions = computed<SelectOption[]>(() =>
  ['photo', 'video', 'album', 'lien', 'evenement', 'texte'].map((v) => ({
    value: v,
    label: t('simulation.media.types.' + v),
  })),
)

const ratioOptions = computed<SelectOption[]>(() =>
  [
    ['1:1', 'r1_1'],
    ['16:9', 'r16_9'],
    ['4:3', 'r4_3'],
    ['9:16', 'r9_16'],
    ['3:4', 'r3_4'],
  ].map(([value, key]) => ({ value, label: t('simulation.media.ratios.' + key) })),
)
</script>
