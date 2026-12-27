<template>
  <div ref="racine" class="relative">
    <button
      type="button"
      class="flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-semibold text-white hover:bg-white/10"
      :aria-expanded="ouvert"
      :title="$t('compte.monCompte')"
      @click="ouvert = !ouvert"
    >
      <font-awesome-icon icon="fas fa-user" />
      <span class="hidden max-w-32 truncate sm:inline xl:hidden">{{ session.compte?.identifiant }}</span>
    </button>
    <div
      v-if="ouvert"
      class="absolute right-0 top-[calc(100%+12px)] w-64 rounded-xl border border-base-300 bg-base-100 p-2 text-base-content shadow-2xl shadow-navy/30"
    >
      <p class="truncate px-3 py-2 text-small text-base-content/70">
        {{ session.compte?.identifiant }}
      </p>
      <router-link to="/compte" class="lien" @click="ouvert = false">
        <font-awesome-icon icon="fas fa-user" /> {{ $t('compte.monCompte') }}
      </router-link>
      <router-link to="/pages" class="lien" @click="ouvert = false">
        <font-awesome-icon icon="fas fa-flag" /> {{ $t('pages.titre') }}
      </router-link>
      <BoutonDeconnexion class="lien" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import BoutonDeconnexion from '@/components/compte/BoutonDeconnexion.vue'
import { useSessionStore } from '@/stores/useSessionStore'

const session = useSessionStore()
const ouvert = ref(false)
const racine = ref<HTMLElement | null>(null)

const clicExterieur = (e: MouseEvent) => {
  if (!racine.value?.contains(e.target as Node)) ouvert.value = false
}
const echap = (e: KeyboardEvent) => {
  if (e.key === 'Escape') ouvert.value = false
}
onMounted(() => {
  document.addEventListener('click', clicExterieur)
  document.addEventListener('keydown', echap)
})
onBeforeUnmount(() => {
  document.removeEventListener('click', clicExterieur)
  document.removeEventListener('keydown', echap)
})
</script>

<style scoped>
@reference '@/assets/styles/main.css';

.lien {
  @apply flex w-full items-center gap-3 rounded-lg px-3 py-2 text-left text-sm font-medium hover:bg-base-200;
}
</style>
