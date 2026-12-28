<template>
  <header class="app-navbar sticky top-0 z-50 text-white">
    <div class="mx-auto flex h-[72px] max-w-7xl items-center justify-between gap-6 px-10">
      <!-- Marque -->
      <router-link to="/home" class="flex items-center" @click="closeAll">
        <AppLogo />
      </router-link>

      <!-- Navigation principale : toujours entièrement visible (web uniquement) -->
      <nav class="flex items-center gap-1" aria-label="Navigation principale">
        <router-link
          v-for="item in mainLinks"
          :key="item.navLink"
          :to="item.navLink"
          class="nav-pill"
          active-class="nav-pill--active"
          @click="closeAll"
        >
          {{ $t(item.short) }}
        </router-link>

        <!-- Données -->
        <div ref="dataMenuRef" class="relative">
          <button
            type="button"
            class="nav-pill inline-flex items-center gap-2"
            :class="{ 'nav-pill--active': isDataRoute }"
            :aria-expanded="dataOpen"
            @click="dataOpen = !dataOpen"
          >
            {{ $t('navbar.short.data') }}
            <font-awesome-icon
              icon="fas fa-chevron-down"
              class="text-pretitle transition-transform"
              :class="{ 'rotate-180': dataOpen }"
            />
          </button>

          <transition name="drop">
            <div
              v-if="dataOpen"
              class="absolute right-0 top-[calc(100%+12px)] w-64 rounded-xl border border-base-300 bg-base-100 p-2 text-base-content shadow-2xl shadow-navy/30"
            >
              <router-link
                v-for="link in dataLinks"
                :key="link.to"
                :to="link.to"
                class="flex items-center justify-between rounded-lg px-3 py-2 text-sm font-medium hover:bg-base-200"
                active-class="bg-base-200"
                @click="closeAll"
              >
                {{ $t(link.label) }}
                <font-awesome-icon icon="fas fa-arrow-right" class="text-pretitle opacity-50" />
              </router-link>
            </div>
          </transition>
        </div>
      </nav>

      <!-- Actions -->
      <div class="flex items-center gap-1 sm:gap-2">
        <LanguageSwitcherButton class="[&_.btn]:text-white" />
        <router-link
          to="/settings"
          class="btn btn-ghost btn-sm btn-square text-white hover:bg-white/10"
          :title="$t('navbar.settings')"
          @click="closeAll"
        >
          <GearIcon class="h-5 w-5" />
        </router-link>
        <router-link to="/simulation" class="btn btn-primary" @click="closeAll">
          {{ $t('navbar.cta') }}
          <font-awesome-icon icon="arrow-up-right" />
        </router-link>
      </div>
    </div>
  </header>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import navigations from '@/config/navigations.ts'
import GearIcon from '@/components/icons/GearIcon.vue'
import AppLogo from '@/components/AppLogo.vue'
import LanguageSwitcherButton from '@/components/switcher/LanguageSwitcherButton.vue'

interface NavItem {
  navTitle: string
  navLink?: string
  navChilds?: NavItem[]
}

const route = useRoute()
const dataOpen = ref(false)
const dataMenuRef = ref<HTMLElement | null>(null)

const entitiesSection = navigations.find((s) => s.sectionName === 'navbar.entities')
const viewsSection = navigations.find((s) => s.sectionName === 'navbar.views')

const entityGroups = (entitiesSection?.navChilds ?? []) as NavItem[]

/** Dropdown « Données » : un lien direct vers la liste de chaque jeu de données */
const dataLinks = entityGroups
  .filter((g) => g.navChilds?.[0]?.navLink)
  .map((g) => ({
    to: g.navChilds![0].navLink as string,
    label: `navbar.dataLinks.${g.navTitle.split('.')[1]}`,
  }))

/** Liens principaux + libellés courts (ex. « Prédiction » pour /simulation) */
const mainLinks = ((viewsSection?.navChilds ?? []) as NavItem[])
  .filter((i) => i.navLink)
  .map((i) => ({
    navLink: i.navLink as string,
    short: `navbar.short.${i.navTitle.split('.').pop()}`,
  }))

const isDataRoute = computed(() =>
  entityGroups.some((g) => g.navChilds?.some((c) => c.navLink && route.path.startsWith(c.navLink))),
)

const closeAll = () => {
  dataOpen.value = false
}

watch(() => route.fullPath, closeAll)

const onClickOutside = (e: MouseEvent) => {
  if (dataOpen.value && dataMenuRef.value && !dataMenuRef.value.contains(e.target as Node)) {
    dataOpen.value = false
  }
}
const onEscape = (e: KeyboardEvent) => {
  if (e.key === 'Escape') closeAll()
}
onMounted(() => {
  document.addEventListener('click', onClickOutside)
  document.addEventListener('keydown', onEscape)
})
onBeforeUnmount(() => {
  document.removeEventListener('click', onClickOutside)
  document.removeEventListener('keydown', onEscape)
})
</script>

<style scoped>
@reference '@/assets/styles/main.css';

.nav-pill {
  @apply rounded-md border border-transparent px-3 py-2 text-button whitespace-nowrap text-white/80 transition-colors hover:text-white;
}
.nav-pill--active {
  @apply border-white/30 bg-white/10 text-white;
}

.drop-enter-active,
.drop-leave-active {
  transition:
    opacity 0.18s ease,
    transform 0.18s ease;
}
.drop-enter-from,
.drop-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}
</style>
