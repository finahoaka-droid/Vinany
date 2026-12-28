<template>
  <!-- Feuille de contenu aux coins arrondis -->
  <section class="page-sheet">
    <div class="mx-auto max-w-7xl px-10 pb-24 pt-20">
      <div v-if="title" class="mb-10 flex items-end justify-between gap-8">
        <div>
          <h2 class="text-[48px] font-bold leading-[1.05] tracking-tight">
            {{ title }} <span class="text-violet">{{ accent }}</span>
          </h2>
          <p v-if="subtitle" class="mt-3 text-body-lg text-navy-60">{{ subtitle }}</p>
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
