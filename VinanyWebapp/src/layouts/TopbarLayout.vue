<template>
  <!-- Coquille e-Fanamby : barre de navigation fixe, pages en-tête + feuille, pied de page -->
  <div class="app-shell flex min-h-dvh flex-col">
    <GenesisTopNavbar />

    <main class="flex-1">
      <!-- Pages refaites : elles posent elles-mêmes leur en-tête et leur feuille -->
      <router-view v-if="pleinePage" />

      <!-- Autres pages (détails, formulaires, réglages) : feuille par défaut -->
      <div v-else class="page-sheet mt-8">
        <div class="mx-auto max-w-7xl px-5 sm:px-8 lg:px-10 pb-16 pt-10 lg:pb-24 lg:pt-16">
          <router-view />
        </div>
      </div>
    </main>

    <AppFooter />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import GenesisTopNavbar from '@/components/navbar/GenesisTopNavbar.vue'
import AppFooter from '@/components/layout/AppFooter.vue'

const route = useRoute()
const pleinePage = computed(() => route.meta.pleinePage === true)
</script>
