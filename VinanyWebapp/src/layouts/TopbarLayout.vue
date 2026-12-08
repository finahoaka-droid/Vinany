<template>
  <div class="flex min-h-dvh flex-col bg-navy">
    <GenesisTopNavbar />

    <main class="relative flex-1">
      <!-- Halo violet derrière la feuille -->
      <div
        class="pointer-events-none absolute inset-x-0 top-0 h-48 bg-[radial-gradient(60%_100%_at_50%_0%,rgb(65_26_255/0.55),transparent_70%)]"
        aria-hidden="true"
      ></div>

      <!-- Feuille de contenu (bords arrondis comme e-Fanamby) -->
      <div
        class="relative mt-2 min-h-[calc(100dvh-4.5rem)] rounded-t-3xl bg-base-200 px-4 py-6 sm:px-6 md:mt-4 md:rounded-t-[32px] md:py-10 lg:px-10"
      >
        <div class="mx-auto w-full max-w-7xl">
          <router-view />
        </div>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import GenesisTopNavbar from '@/components/navbar/GenesisTopNavbar.vue'
</script>
