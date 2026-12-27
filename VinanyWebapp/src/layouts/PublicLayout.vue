<template>
  <div class="flex min-h-dvh flex-col bg-navy">
    <header class="bg-navy text-white">
      <div
        class="mx-auto flex h-16 w-full max-w-7xl items-center justify-between gap-4 px-4 sm:px-6 md:h-[72px] lg:px-10"
      >
        <router-link to="/" :aria-label="$t('navbar.home')"><AppLogo /></router-link>
        <nav
          v-if="!session.compte?.motDePasseAChanger"
          class="flex items-center gap-2"
          :aria-label="$t('compte.navigation')"
        >
          <router-link v-if="session.estConnecte" to="/home" class="btn btn-primary btn-sm">
            {{ $t('compte.ouvrirEspace') }}
          </router-link>
          <template v-else>
            <router-link
              to="/connexion"
              class="flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-semibold text-white hover:bg-white/10"
            >
              {{ $t('compte.seConnecter') }}
            </router-link>
            <router-link to="/inscription" class="btn btn-primary btn-sm hidden xs:inline-flex">
              {{ $t('compte.creer') }}
            </router-link>
          </template>
        </nav>
      </div>
    </header>

    <main class="flex-1 rounded-t-3xl bg-base-200 px-4 py-6 sm:px-6 md:py-10 lg:px-10">
      <div class="mx-auto w-full max-w-7xl"><router-view /></div>
    </main>

    <footer class="bg-base-200 px-4 pb-8 text-center">
      <router-link to="/donnees-personnelles" class="link-ds text-base-content">
        {{ $t('donneesPersonnelles.titre') }}
      </router-link>
    </footer>
  </div>
</template>

<script setup lang="ts">
import AppLogo from '@/components/AppLogo.vue'
import { useSessionStore } from '@/stores/useSessionStore'

const session = useSessionStore()
</script>
