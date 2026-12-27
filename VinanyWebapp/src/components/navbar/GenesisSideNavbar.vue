<template>
  <aside class="flex flex-col bg-navy text-white">
    <!-- Marque -->
    <div class="flex h-16 items-center justify-between px-6 md:h-[76px]">
      <router-link to="/home" @click="emit('navigate')">
        <AppLogo />
      </router-link>
      <button
        type="button"
        class="btn btn-ghost btn-sm btn-square text-white hover:bg-white/10 lg:hidden"
        aria-label="Fermer"
        @click="emit('navigate')"
      >
        <font-awesome-icon icon="fas fa-xmark" class="text-lg" />
      </button>
    </div>

    <nav class="flex-1 overflow-y-auto px-4 pb-4">
      <SelecteurPage integre class="mb-3" />
      <ul class="flex flex-col gap-1">
        <li>
          <router-link to="/home" class="side-link" @click="emit('navigate')">
            <HomeIcon class="h-4 w-4" /> {{ $t('navbar.home') }}
          </router-link>
        </li>
        <li>
          <router-link to="/pages" class="side-link" @click="emit('navigate')">
            <font-awesome-icon icon="fas fa-flag" /> {{ $t('pages.titre') }}
          </router-link>
        </li>
        <li>
          <router-link to="/settings" class="side-link" @click="emit('navigate')">
            <GearIcon class="h-4 w-4" /> {{ $t('navbar.settings') }}
          </router-link>
        </li>
        <li>
          <router-link to="/compte" class="side-link" @click="emit('navigate')">
            <font-awesome-icon icon="fas fa-user" />
            <span class="truncate">{{ session.compte?.identifiant }}</span>
          </router-link>
        </li>
        <li><BoutonDeconnexion class="side-link w-full" /></li>
      </ul>

      <div v-for="section in navigations" :key="section.sectionName" class="mt-6">
        <p class="pretitle mb-2 flex items-center gap-2 px-3 text-white/40">
          {{ $t(section.sectionName) }}
        </p>
        <GenesisNavList :items="section.navChilds" @navigate="emit('navigate')" />
      </div>
    </nav>

    <!-- Carte d'appel à l'action -->
    <div class="p-4">
      <div class="bg-gradient-night cut-tr relative overflow-hidden rounded-2xl p-5 [--cut:18px]">
        <p class="text-sm font-bold leading-snug">
          Prédisez l'impact de votre prochaine publication.
        </p>
        <router-link
          to="/simulation"
          class="btn btn-primary btn-sm mt-4 w-full"
          @click="emit('navigate')"
        >
          {{ $t('navbar.cta') }} <font-awesome-icon icon="arrow-up-right" />
        </router-link>
      </div>
    </div>
  </aside>
</template>

<script setup lang="ts">
import GenesisNavList from './GenesisNavList.vue'
import navigations from '@/config/navigations.ts'
import HomeIcon from '@/components/icons/HomeIcon.vue'
import GearIcon from '@/components/icons/GearIcon.vue'
import AppLogo from '@/components/AppLogo.vue'
import BoutonDeconnexion from '@/components/compte/BoutonDeconnexion.vue'
import SelecteurPage from '@/components/page/SelecteurPage.vue'
import { useSessionStore } from '@/stores/useSessionStore'

const emit = defineEmits<{ navigate: [] }>()
const session = useSessionStore()
</script>

<style scoped>
@reference '@/assets/styles/main.css';

.side-link {
  @apply flex items-center gap-3 rounded-md px-3 py-3 text-button text-white/70 transition-colors hover:bg-white/5 hover:text-white;
}
.side-link.router-link-active {
  @apply bg-white/10 text-white;
  box-shadow: inset 3px 0 0 var(--color-green);
}
</style>
