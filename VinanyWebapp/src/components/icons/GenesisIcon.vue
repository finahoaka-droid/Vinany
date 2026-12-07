<template>
  <font-awesome-icon :icon="name" />
</template>

<script setup lang="ts">
import { FontAwesomeIcon } from '@fortawesome/vue-fontawesome'

defineProps<{
  /** Ex: "fas fa-heart" */
  name: string
}>()
</script>
