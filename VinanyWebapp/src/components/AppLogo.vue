<template>
  <img
    :src="logoSrc"
    :alt="$t('projectName')"
    :style="{ height: size + 'px' }"
    class="w-auto max-w-none shrink-0 select-none object-contain"
  />
</template>

<script setup lang="ts">
import logoSrc from '@/assets/images/logo-vinany.png'

withDefaults(defineProps<{ size?: string }>(), { size: '24' })
</script>
