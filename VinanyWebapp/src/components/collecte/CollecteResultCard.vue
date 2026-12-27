<template>
  <SectionCard
    :title="$t('collecte.success')"
    :subtitle="$t('collecte.result.subtitle')"
    icon="fas fa-check"
    tone="success"
    success
  >
    <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
      <StatCard
        :title="$t('collecte.result.publications')"
        :value="resultat.nbPublicationsCollectees"
        :description="$t('collecte.result.publicationsDesc')"
      />
      <StatCard
        :title="$t('collecte.result.brutes')"
        :value="resultat.nbLignesBrutes"
        :description="$t('collecte.result.brutesDesc')"
        tone="secondary"
      />
      <StatCard
        :title="$t('collecte.result.encoded')"
        :value="resultat.nbLignesEncoded"
        :description="$t('collecte.result.encodedDesc')"
        tone="accent"
      />
    </div>

    <div
      v-if="resultat.cheminCsvTrace"
      class="p-3 bg-base-200/70 rounded-lg text-xs font-mono text-base-content/80 flex items-center gap-2 overflow-x-auto"
    >
      <GenesisIcon name="fas fa-file-csv" class="text-success text-base" />
      <span class="truncate"
        >{{ $t('collecte.result.trace') }} : {{ resultat.cheminCsvTrace }}</span
      >
    </div>

    <div
      v-if="resultat.cheminCsvTraceEncoded"
      class="p-3 bg-base-200/70 rounded-lg text-xs font-mono text-base-content/80 flex items-center gap-2 overflow-x-auto"
    >
      <GenesisIcon name="fas fa-file-csv" class="text-accent text-base" />
      <span class="truncate"
        >{{ $t('collecte.result.traceEncoded') }} : {{ resultat.cheminCsvTraceEncoded }}</span
      >
    </div>

    <div class="flex flex-wrap items-center gap-3 pt-2">
      <GenesisButton
        class="btn-sm btn-outline btn-primary"
        icon="fas fa-table"
        :label="$t('collecte.viewBrute')"
        @click="router.push('/donneesFacebookBrutes')"
      />
      <GenesisButton
        class="btn-sm btn-outline btn-secondary"
        icon="fas fa-microchip"
        :label="$t('collecte.viewEncoded')"
        @click="router.push('/donneesFacebookEncodeds')"
      />
      <!-- <GenesisButton
        class="btn-sm btn-primary"
        icon="fas fa-robot"
        :label="$t('collecte.result.goModels')"
        @click="router.push('/modelesClassificationFacebooks')"
      /> -->
    </div>
  </SectionCard>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import SectionCard from '@/components/common/SectionCard.vue'
import StatCard from '@/components/common/StatCard.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import type { CollecteResultat } from '@/models/CollecteModel'

defineProps<{ resultat: CollecteResultat }>()

const router = useRouter()
</script>
