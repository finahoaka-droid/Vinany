<template>
  <div class="space-y-3 text-sm">
    <p>{{ $t(`pages.jeton.etats.${acces.etatCode}`) }}</p>
    <AlertBanner
      v-if="echeance && echeanceProche(acces)"
      type="warning"
      :message="$t('pages.jeton.rappel', { date: formatDate(echeance) })"
    />
    <template v-if="acces.application">
      <ul class="space-y-1">
        <li v-for="p in acces.permissions" :key="p.code" class="flex items-center gap-2">
          <GenesisIcon
            :name="p.accordee ? 'fas fa-circle-check' : 'fas fa-triangle-exclamation'"
            :class="p.accordee ? 'text-success' : 'text-warning'"
          />
          <span>{{ p.libelle }}</span>
          <span v-if="!p.accordee" class="font-bold">({{ $t('pages.jeton.nonAccorde') }})</span>
        </li>
      </ul>
      <dl class="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1">
        <dt class="text-base-content/70">{{ $t('pages.jeton.expiration') }}</dt>
        <dd>
          {{ acces.dateExpiration ? formatDate(acces.dateExpiration) : $t('pages.jeton.sansFin') }}
        </dd>
        <template v-if="acces.dateFinDonnees">
          <dt class="text-base-content/70">{{ $t('pages.jeton.finDonnees') }}</dt>
          <dd>{{ formatDate(acces.dateFinDonnees) }}</dd>
        </template>
        <template v-if="acces.dateEmission">
          <dt class="text-base-content/70">{{ $t('pages.jeton.emission') }}</dt>
          <dd>{{ formatDate(acces.dateEmission) }}</dd>
        </template>
        <dt class="text-base-content/70">{{ $t('pages.jeton.application') }}</dt>
        <dd>{{ acces.application }}</dd>
      </dl>
    </template>
    <p v-if="acces.dateControle" class="text-base-content/70">
      {{ $t('pages.jeton.controle', { date: formatDate(acces.dateControle) }) }}
    </p>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import GenesisIcon from '@/components/icons/GenesisIcon.vue'
import { echeanceDe, echeanceProche, type AccesPage } from '@/models/PageModel'
import { formatDate } from '@/utils/dates'

const props = defineProps<{ acces: AccesPage }>()
const echeance = computed(() => echeanceDe(props.acces))
</script>
