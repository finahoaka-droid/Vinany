<template>
  <div class="card bg-base-200/60 border border-base-300 p-4">
    <div class="flex flex-col sm:flex-row items-center justify-between gap-4">
      <p class="text-xs text-base-content/70 text-center sm:text-left">
        {{ $t('entrainement.nextSteps') }}
      </p>
      <div class="flex items-center gap-3">
        <GenesisButton
          class="btn-sm btn-primary"
          icon="fas fa-wand-magic-sparkles"
          :label="$t('entrainement.predict')"
          @click="router.push('/simulation')"
        />
        <!-- <GenesisButton
          class="btn-sm btn-outline btn-secondary"
          icon="fas fa-microchip"
          :label="$t('entrainement.viewEncoded')"
          @click="router.push('/donneesFacebookEncodeds')"
        /> -->
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import GenesisButton from '@/components/button/GenesisButton.vue'

const router = useRouter()
</script>
