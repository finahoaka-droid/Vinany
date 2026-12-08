<template>
  <PhosphorIcon :icon="name" />
</template>

<script setup lang="ts">
import PhosphorIcon from '@/components/icons/PhosphorIcon.vue'

defineProps<{
  /** Ex : "fas fa-heart" (traduit vers l'icône Phosphor équivalente) */
  name: string
}>()
</script>
