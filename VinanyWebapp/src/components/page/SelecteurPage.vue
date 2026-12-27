<template>
  <router-link v-if="!pages.active" to="/pages" class="bouton">
    <font-awesome-icon icon="fas fa-plus" /> {{ $t('pages.ajouter') }}
  </router-link>
  <div v-else ref="racine" class="relative">
    <button
      type="button"
      class="bouton"
      :class="{ 'w-full': integre }"
      :aria-expanded="ouvert"
      :title="$t('pages.changer')"
      @click="ouvert = !ouvert"
    >
      <font-awesome-icon icon="fas fa-flag" />
      <span class="truncate" :class="integre ? 'flex-1 text-left' : 'max-w-28'">
        {{ pages.libelle(pages.active) }}
      </span>
      <font-awesome-icon icon="fas fa-chevron-down" :class="{ 'rotate-180': ouvert }" />
    </button>
    <div
      v-if="ouvert"
      class="rounded-xl border border-base-300 bg-base-100 p-2 text-base-content"
      :class="
        integre ? 'mt-1' : 'absolute right-0 top-[calc(100%+12px)] w-72 shadow-2xl shadow-navy/30'
      "
    >
      <p v-if="erreur" class="px-3 py-2 text-sm text-error" role="alert">{{ erreur }}</p>
      <ul class="max-h-72 overflow-y-auto">
        <li v-for="page in pages.pages" :key="page.id">
          <button
            type="button"
            class="ligne"
            :class="{ 'bg-base-200': page.id === pages.active.id }"
            :aria-current="page.id === pages.active.id"
            :disabled="enCours"
            @click="choisir(page.id)"
          >
            <span class="min-w-0 flex-1 truncate">{{ pages.libelle(page) }}</span>
            <StatusBadge
              v-if="page.typeCode === 'NON_ENREGISTREE'"
              small
              :label="page.typeLibelle"
            />
          </button>
        </li>
      </ul>
      <router-link
        to="/pages"
        class="ligne mt-1 border-t border-base-300 font-bold"
        @click="ouvert = false"
      >
        {{ $t('pages.gerer') }}
      </router-link>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import StatusBadge from '@/components/common/StatusBadge.vue'
import { useChangementPage } from '@/composables/useChangementPage'
import { usePagesStore } from '@/stores/usePagesStore'

/** integre : la liste s'ouvre dans le menu latéral ou mobile au lieu de flotter. */
defineProps<{ integre?: boolean }>()

const pages = usePagesStore()
const { enCours, erreur, changer } = useChangementPage()
const ouvert = ref(false)
const racine = ref<HTMLElement | null>(null)

function choisir(id: string) {
  if (id === pages.active?.id) ouvert.value = false
  else changer(id)
}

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

.bouton {
  @apply flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-semibold text-white hover:bg-white/10;
}
.ligne {
  @apply flex w-full items-center gap-3 rounded-lg px-3 py-2 text-left text-sm font-medium hover:bg-base-200;
}
</style>
