<template>
  <header class="sticky top-0 z-50 bg-navy text-white">
    <div
      class="mx-auto flex h-16 max-w-7xl items-center justify-between gap-4 px-4 sm:px-6 md:h-[72px] lg:px-10"
    >
      <!-- Marque -->
      <router-link to="/home" class="flex items-center" @click="closeAll">
        <AppLogo size="26" with-text text-class="text-lg" />
      </router-link>

      <!-- Navigation principale (desktop) -->
      <nav class="hidden items-center gap-1 lg:flex" aria-label="Navigation principale">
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

        <!-- Données (entités) -->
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
              class="text-[10px] transition-transform"
              :class="{ 'rotate-180': dataOpen }"
            />
          </button>

          <transition name="drop">
            <div
              v-if="dataOpen"
              class="absolute right-0 top-[calc(100%+12px)] w-[min(92vw,560px)] rounded-2xl border border-base-300 bg-base-100 p-3 text-base-content shadow-2xl shadow-navy/30"
            >
              <div class="grid gap-2 sm:grid-cols-3">
                <div
                  v-for="group in entityGroups"
                  :key="group.navTitle"
                  class="rounded-xl bg-base-200 p-3"
                >
                  <p class="eyebrow mb-2 text-base-content/60">{{ $t(group.navTitle) }}</p>
                  <router-link
                    v-for="child in group.navChilds"
                    :key="child.navLink"
                    :to="child.navLink ?? '/'"
                    class="flex items-center justify-between rounded-lg px-2 py-1.5 text-sm font-medium hover:bg-base-100"
                    @click="closeAll"
                  >
                    {{ $t(child.navTitle) }}
                    <font-awesome-icon icon="fas fa-arrow-right" class="text-[10px] opacity-50" />
                  </router-link>
                </div>
              </div>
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
          class="btn btn-accent btn-sm hidden h-10 px-4 md:inline-flex"
          @click="closeAll"
        >
          {{ $t('navbar.cta') }}
          <span class="arrow-chip">↗</span>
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

        <p class="eyebrow mb-2 mt-5 px-4 text-white/50">{{ $t('navbar.short.data') }}</p>
        <div class="grid gap-2 sm:grid-cols-3">
          <div
            v-for="group in entityGroups"
            :key="group.navTitle"
            class="glass-dark rounded-xl p-3"
          >
            <p class="mb-1 text-sm font-semibold text-white">{{ $t(group.navTitle) }}</p>
            <router-link
              v-for="child in group.navChilds"
              :key="child.navLink"
              :to="child.navLink ?? '/'"
              class="block rounded-lg px-2 py-1.5 text-sm text-white/70 hover:bg-white/5 hover:text-white"
              @click="closeAll"
            >
              {{ $t(child.navTitle) }}
            </router-link>
          </div>
        </div>

        <div class="mt-5 flex items-center gap-3">
          <router-link to="/simulation" class="btn btn-accent flex-1" @click="closeAll">
            {{ $t('navbar.cta') }} ↗
          </router-link>
          <LanguageSwitcherButton class="[&_.btn]:text-white" />
        </div>
      </div>
    </transition>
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
const mobileOpen = ref(false)
const dataOpen = ref(false)
const dataMenuRef = ref<HTMLElement | null>(null)

const entitiesSection = navigations.find((s) => s.sectionName === 'navbar.entities')
const viewsSection = navigations.find((s) => s.sectionName === 'navbar.views')

const entityGroups = (entitiesSection?.navChilds ?? []) as NavItem[]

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
  @apply rounded-[10px] border border-transparent px-4 py-2 text-sm font-semibold text-white/75 transition-colors hover:text-white xl:px-5;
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
