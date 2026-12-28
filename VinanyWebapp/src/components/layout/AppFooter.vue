<template>
  <footer class="app-footer text-white">
    <div class="mx-auto flex max-w-7xl items-center justify-between px-10 py-10">
      <router-link to="/home" aria-label="Accueil"><AppLogo /></router-link>
      <nav class="flex items-center gap-2 text-small text-white/75">
        <span>Prototype Akademia Fanamby</span>
        <template v-for="l in links" :key="l.to">
          <span aria-hidden="true">·</span>
          <router-link :to="l.to" class="hover:text-white">{{ l.label }}</router-link>
        </template>
      </nav>
    </div>
  </footer>
</template>

<script setup lang="ts">
import AppLogo from '@/components/AppLogo.vue'

const links = [
  { to: '/collecte', label: 'Collecte' },
  { to: '/entrainement', label: 'Entraînement' },
  { to: '/simulation', label: 'Prédiction' },
  { to: '/recommandation', label: 'Recommandation' },
]
</script>
