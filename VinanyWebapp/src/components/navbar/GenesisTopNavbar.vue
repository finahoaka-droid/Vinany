<template>
  <header class="app-navbar sticky top-0 z-50 text-white">
    <div
      class="mx-auto flex h-16 max-w-7xl items-center justify-between gap-4 px-5 sm:px-8 lg:h-[72px] lg:px-10"
    >
      <!-- Marque -->
      <router-link to="/home" class="flex items-center" @click="closeAll">
        <AppLogo />
      </router-link>

      <!-- Navigation principale : entière dès la tablette paysage, sinon menu -->
      <nav
        ref="navRef"
        class="relative hidden items-center gap-1 lg:flex"
        aria-label="Navigation principale"
      >
        <!-- Pastille de la page active : elle glisse d'un lien à l'autre -->
        <span
          class="nav-indicator"
          :class="{ 'nav-indicator--ready': indicateur.pret }"
          :style="{
            transform: `translateX(${indicateur.x}px)`,
            width: `${indicateur.w}px`,
            opacity: indicateur.visible ? 1 : 0,
          }"
          aria-hidden="true"
        ></span>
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
        <LanguageSwitcherButton class="hidden sm:block [&_.btn]:text-white" />
        <router-link
          to="/settings"
          class="btn btn-ghost btn-sm btn-square text-white hover:bg-white/10"
          :title="$t('navbar.settings')"
          @click="closeAll"
        >
          <GearIcon class="h-5 w-5" />
        </router-link>
        <router-link
          to="/simulation"
          class="btn btn-primary hidden md:inline-flex"
          @click="closeAll"
        >
          {{ $t('navbar.cta') }}
          <font-awesome-icon icon="arrow-up-right" />
        </router-link>

        <!-- Burger (mobile / tablette) -->
        <button
          type="button"
          class="btn btn-ghost btn-sm btn-square text-white hover:bg-white/10 lg:hidden"
          :aria-label="$t('navbar.menu')"
          :aria-expanded="mobileOpen"
          @click="mobileOpen = !mobileOpen"
        >
          <font-awesome-icon :icon="mobileOpen ? 'fas fa-xmark' : 'fas fa-bars'" class="text-lg" />
        </button>
      </div>
    </div>

    <!-- Panneau mobile -->
    <transition name="drop">
      <div
        v-if="mobileOpen"
        class="max-h-[calc(100dvh-4rem)] overflow-y-auto border-t border-white/10 bg-navy px-4 pb-6 pt-3 sm:px-6 lg:hidden"
      >
        <nav class="flex flex-col gap-1">
          <router-link
            v-for="item in mainLinks"
            :key="item.navLink"
            :to="item.navLink"
            class="flex items-center justify-between rounded-xl px-4 py-3 text-base font-semibold text-white/80 hover:bg-white/5"
            active-class="!bg-white/10 !text-white"
            @click="closeAll"
          >
            {{ $t(item.short) }}
            <font-awesome-icon icon="fas fa-arrow-right" class="text-xs opacity-50" />
          </router-link>
        </nav>

        <p class="pretitle mb-2 mt-5 px-4 text-white/50">{{ $t('navbar.short.data') }}</p>
        <nav class="flex flex-col gap-1">
          <router-link
            v-for="link in dataLinks"
            :key="link.to"
            :to="link.to"
            class="flex items-center justify-between rounded-xl px-4 py-3 text-base font-semibold text-white/80 hover:bg-white/5"
            active-class="!bg-white/10 !text-white"
            @click="closeAll"
          >
            {{ $t(link.label) }}
            <font-awesome-icon icon="fas fa-arrow-right" class="text-xs opacity-50" />
          </router-link>
        </nav>

        <div class="mt-5 flex items-center gap-3">
          <router-link to="/simulation" class="btn btn-primary flex-1" @click="closeAll">
            {{ $t('navbar.cta') }} ↗
          </router-link>
          <LanguageSwitcherButton class="[&_.btn]:text-white" />
        </div>
      </div>
    </transition>
  </header>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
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
const mobileOpen = ref(false)
const dataOpen = ref(false)
const dataMenuRef = ref<HTMLElement | null>(null)
const navRef = ref<HTMLElement | null>(null)

/** Position de la pastille active (glisse en douceur quand on change de page) */
const indicateur = reactive({ x: 0, w: 0, visible: false, pret: false })
function placerIndicateur() {
  const nav = navRef.value
  const actif = nav?.querySelector<HTMLElement>('.nav-pill--active')
  if (!nav || !actif) {
    indicateur.visible = false
    return
  }
  // mesure par rapport à la barre (le bouton « Données » est dans un sous-bloc)
  indicateur.x = actif.getBoundingClientRect().left - nav.getBoundingClientRect().left
  indicateur.w = actif.getBoundingClientRect().width
  indicateur.visible = true
  // la première position est posée sans animation, les suivantes glissent
  if (!indicateur.pret) requestAnimationFrame(() => (indicateur.pret = true))
}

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
  mobileOpen.value = false
  dataOpen.value = false
}

watch(
  () => route.fullPath,
  () => {
    closeAll()
    nextTick(placerIndicateur)
  },
)

const onClickOutside = (e: MouseEvent) => {
  if (dataOpen.value && dataMenuRef.value && !dataMenuRef.value.contains(e.target as Node)) {
    dataOpen.value = false
  }
}
const onEscape = (e: KeyboardEvent) => {
  if (e.key === 'Escape') closeAll()
}
onMounted(() => {
  nextTick(placerIndicateur)
  document.fonts?.ready.then(placerIndicateur)
  window.addEventListener('resize', placerIndicateur)
  document.addEventListener('click', onClickOutside)
  document.addEventListener('keydown', onEscape)
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', placerIndicateur)
  document.removeEventListener('click', onClickOutside)
  document.removeEventListener('keydown', onEscape)
})
</script>

<style scoped>
@reference '@/assets/styles/main.css';

.nav-pill {
  @apply rounded-md border border-transparent px-3 py-2 text-button whitespace-nowrap text-white/80 transition-colors hover:text-white;
}
.nav-pill {
  position: relative;
  z-index: 1;
}
.nav-pill--active {
  @apply text-white;
}

/* Pastille qui glisse sous le lien actif */
.nav-indicator {
  position: absolute;
  left: 0;
  top: 50%;
  height: 38px;
  margin-top: -19px;
  border-radius: 0.375rem;
  border: 1px solid rgb(255 255 255 / 0.3);
  background-color: rgb(255 255 255 / 0.1);
  pointer-events: none;
}
.nav-indicator--ready {
  transition:
    transform 0.4s cubic-bezier(0.22, 1, 0.36, 1),
    width 0.4s cubic-bezier(0.22, 1, 0.36, 1),
    opacity 0.2s ease;
}
@media (prefers-reduced-motion: reduce) {
  .nav-indicator--ready {
    transition: none;
  }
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
