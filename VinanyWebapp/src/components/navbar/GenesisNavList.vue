<template>
  <ul
    class="flex flex-col gap-0.5"
    :class="{ 'ml-3 mt-0.5 border-l border-white/10 pl-2': nested }"
  >
    <li v-for="item in items" :key="item.navTitle">
      <router-link
        v-if="item.navLink"
        :to="item.navLink"
        class="nav-link"
        :class="{ 'nav-link--exact': $route.path === item.navLink }"
        @click="emit('navigate')"
      >
        {{ $t(item.navTitle) }}
      </router-link>

      <details
        v-if="item.navChilds"
        class="group"
        :open="item.navChilds?.some((child) => child.navLink === $route.path)"
      >
        <summary class="nav-link cursor-pointer list-none justify-between">
          <span>{{ $t(item.navTitle) }}</span>
          <font-awesome-icon
            icon="fas fa-chevron-down"
            class="text-[10px] opacity-60 transition-transform group-open:rotate-180"
          />
        </summary>
        <GenesisNavList :items="item.navChilds" nested @navigate="emit('navigate')" />
      </details>
    </li>
  </ul>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router'

interface NavItem {
  navTitle: string
  navLink?: string
  navChilds?: NavItem[]
}

defineProps<{
  items: NavItem[]
  nested?: boolean
}>()

const emit = defineEmits<{ navigate: [] }>()
const $route = useRoute()
</script>

<style scoped>
@reference '@/assets/styles/main.css';

.nav-link {
  @apply flex items-center gap-2 rounded-[10px] px-3 py-2 text-sm font-medium text-white/65 transition-colors hover:bg-white/5 hover:text-white;
}
summary.nav-link::-webkit-details-marker {
  display: none;
}
.nav-link--exact {
  @apply bg-white/10 font-semibold text-white;
  box-shadow: inset 3px 0 0 var(--color-green);
}
</style>
