<template>
  <div class="min-h-dvh bg-navy lg:flex">
    <!-- Barre mobile -->
    <header
      class="sticky top-0 z-40 flex h-16 items-center justify-between bg-navy px-4 text-white sm:px-6 lg:hidden"
    >
      <router-link to="/home"><AppLogo size="24" with-text /></router-link>
      <button
        type="button"
        class="btn btn-ghost btn-sm btn-square text-white hover:bg-white/10"
        :aria-label="$t('navbar.menu')"
        @click="drawerOpen = true"
      >
        <font-awesome-icon icon="fas fa-bars" class="text-lg" />
      </button>
    </header>

    <!-- Overlay mobile -->
    <transition name="fade">
      <div
        v-if="drawerOpen"
        class="fixed inset-0 z-40 bg-navy/60 backdrop-blur-sm lg:hidden"
        @click="drawerOpen = false"
      ></div>
    </transition>

    <!-- Sidebar : tiroir sur mobile, fixe sur desktop -->
    <GenesisSideNavbar
      class="fixed inset-y-0 left-0 z-50 w-[280px] transition-transform duration-300 lg:sticky lg:top-0 lg:h-dvh lg:translate-x-0"
      :class="drawerOpen ? 'translate-x-0' : '-translate-x-full'"
      @navigate="drawerOpen = false"
    />

    <!-- Contenu -->
    <main class="min-w-0 flex-1 lg:py-3 lg:pr-3">
      <div
        class="min-h-[calc(100dvh-4rem)] rounded-t-3xl bg-base-200 px-4 py-6 sm:px-6 md:py-10 lg:min-h-full lg:rounded-[28px] lg:px-10"
      >
        <div class="mx-auto w-full max-w-7xl">
          <router-view />
        </div>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import GenesisSideNavbar from '@/components/navbar/GenesisSideNavbar.vue'
import AppLogo from '@/components/AppLogo.vue'

const drawerOpen = ref(false)
const route = useRoute()
watch(
  () => route.fullPath,
  () => (drawerOpen.value = false),
)
</script>

<style scoped>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
