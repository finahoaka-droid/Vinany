<template>
  <!-- Feuille de contenu aux coins arrondis -->
  <section class="page-sheet">
    <div class="mx-auto max-w-7xl px-5 sm:px-8 lg:px-10 pb-16 pt-12 lg:pb-24 lg:pt-20">
      <div
        v-if="title"
        class="mb-8 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between sm:gap-8 lg:mb-10"
      >
        <div>
          <h2 class="text-h2">
            {{ title }} <span class="text-violet">{{ accent }}</span>
          </h2>
          <p v-if="subtitle" class="mt-2 text-body text-navy-60">{{ subtitle }}</p>
        </div>
        <slot name="actions" />
      </div>
      <slot />
    </div>
  </section>
</template>

<script setup lang="ts">
defineProps<{
  title?: string
  /** Fin du titre, en violet (violet clair en mode sombre, voir main.css) */
  accent?: string
  subtitle?: string
}>()
</script>
