<template>
  <SectionCard :title="$t('entrainement.running')" icon="fas fa-gear" highlighted>
    <p class="text-xs sm:text-sm text-base-content/70 max-w-2xl">
      {{ $t('entrainement.runningDetail') }}
    </p>
    <ProgressBar indeterminate thin />
  </SectionCard>
</template>

<script setup lang="ts">
import SectionCard from '@/components/common/SectionCard.vue'
import ProgressBar from '@/components/common/ProgressBar.vue'
</script>
