<template>
  <!--
    Liste déroulante maison, au même style que le menu « Données » de la barre :
    carte arrondie, options en lignes avec survol, coche sur l'option choisie.
    Clavier : ↑ ↓ pour parcourir, Entrée pour choisir, Échap pour fermer.
  -->
  <div
    :class="[
      'flex',
      { 'flex-col items-start w-auto': !rowInput },
      { 'items-center gap-2': rowInput },
    ]"
  >
    <div v-if="label || $slots.label" class="flex gap-2 bg-transparent">
      <label
        :id="inputId + '-label'"
        :for="inputId"
        class="label font-medium text-neutral"
        :class="{ 'whitespace-nowrap': rowInput }"
      >
        <slot name="label">{{ label }}</slot>
      </label>
    </div>

    <div ref="rootRef" class="relative w-full flex-grow">
      <div class="flex items-center">
        <slot name="prefix"></slot>

        <button
          :id="inputId"
          ref="buttonRef"
          type="button"
          class="select w-full cursor-pointer text-left"
          :class="{ 'border-error': violation, 'opacity-50': loading, 'select-sm': small }"
          :disabled="loading || !!$attrs.disabled"
          aria-haspopup="listbox"
          :aria-expanded="open"
          :aria-labelledby="label ? inputId + '-label' : undefined"
          @click="basculer"
          @keydown="clavier"
        >
          <span class="block truncate" :class="{ 'opacity-60': !selected }">
            {{ selected ? selected.label : (placeholder ?? '-- Choisir --') }}
          </span>
        </button>

        <slot name="suffix"></slot>
      </div>

      <!-- Pour la validation des formulaires (attribut required) -->
      <input
        v-if="$attrs.required !== undefined && $attrs.required !== false"
        class="pointer-events-none absolute bottom-0 left-4 h-px w-px opacity-0"
        tabindex="-1"
        aria-hidden="true"
        :value="selected ? String(selected.value) : ''"
        required
      />

      <transition name="select-drop">
        <ul
          v-if="open"
          ref="listRef"
          class="select-menu"
          role="listbox"
          :aria-labelledby="label ? inputId + '-label' : undefined"
          @keydown="clavier"
        >
          <li v-if="loading" class="select-menu__empty">Chargement…</li>
          <li
            v-for="(option, i) in choix"
            v-else
            :key="String(option.value)"
            role="option"
            class="select-menu__item"
            :class="{ 'is-active': i === actif, 'is-selected': estChoisi(option) }"
            :aria-selected="estChoisi(option)"
            @mouseenter="actif = i"
            @mousedown.prevent="choisir(option)"
          >
            <span class="truncate">{{ option.label }}</span>
            <font-awesome-icon v-if="estChoisi(option)" icon="check" class="shrink-0" />
          </li>
        </ul>
      </transition>

      <ErrorMessage v-if="violation" :message="violation" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import type { SelectOption } from '@/models/SelectOption'
import ErrorMessage from '@/components/common/ErrorMessage.vue'

defineOptions({
  name: 'GenesisSelect',
  inheritAttrs: false,
})

const props = defineProps<{
  label?: string
  placeholder?: string
  modelValue?: string | number | null
  options: SelectOption[]
  loading?: boolean
  rowInput?: boolean
  violation?: string
  /** Ajoute en tête une option vide qu'on peut choisir (libellé = placeholder) */
  allowEmpty?: boolean
  small?: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string | number | null): void
}>()

const open = ref(false)
const actif = ref(0)
const rootRef = ref<HTMLElement | null>(null)
const buttonRef = ref<HTMLButtonElement | null>(null)
const listRef = ref<HTMLElement | null>(null)

const inputId = computed(() =>
  props.label
    ? 'select-' + props.label.replace(/\s+/g, '-').toLowerCase()
    : 'select-' + Math.random().toString(36).substring(2, 8),
)

const choix = computed<SelectOption[]>(() =>
  props.allowEmpty
    ? [{ value: '', label: props.placeholder ?? '—' } as SelectOption, ...props.options]
    : props.options,
)

const estChoisi = (o: SelectOption) =>
  String(o.value) === String(props.modelValue ?? '') &&
  (props.allowEmpty || props.modelValue !== '')

const selected = computed(() => {
  const o = choix.value.find((c) => estChoisi(c))
  return o && (props.allowEmpty || o.value !== '') ? o : undefined
})

function ouvrir() {
  open.value = true
  const i = choix.value.findIndex((c) => estChoisi(c))
  actif.value = i >= 0 ? i : 0
  nextTick(() => {
    const el = listRef.value?.children[actif.value] as HTMLElement | undefined
    el?.scrollIntoView({ block: 'nearest' })
  })
}
function fermer() {
  open.value = false
}
function basculer() {
  if (open.value) fermer()
  else ouvrir()
}

function choisir(o: SelectOption) {
  emit('update:modelValue', o.value === '' ? (props.allowEmpty ? '' : null) : o.value)
  fermer()
  buttonRef.value?.focus()
}

function clavier(e: KeyboardEvent) {
  const n = choix.value.length
  if (!open.value && ['ArrowDown', 'ArrowUp', 'Enter', ' '].includes(e.key)) {
    e.preventDefault()
    ouvrir()
    return
  }
  if (!open.value) return
  if (e.key === 'ArrowDown') {
    e.preventDefault()
    actif.value = (actif.value + 1) % n
  } else if (e.key === 'ArrowUp') {
    e.preventDefault()
    actif.value = (actif.value - 1 + n) % n
  } else if (e.key === 'Enter' || e.key === ' ') {
    e.preventDefault()
    if (choix.value[actif.value]) choisir(choix.value[actif.value])
  } else if (e.key === 'Escape' || e.key === 'Tab') {
    fermer()
  }
  nextTick(() => {
    const el = listRef.value?.children[actif.value] as HTMLElement | undefined
    el?.scrollIntoView({ block: 'nearest' })
  })
}

const dehors = (e: MouseEvent) => {
  if (open.value && rootRef.value && !rootRef.value.contains(e.target as Node)) fermer()
}
onMounted(() => document.addEventListener('mousedown', dehors))
onBeforeUnmount(() => document.removeEventListener('mousedown', dehors))
</script>

<style scoped>
.select-drop-enter-active,
.select-drop-leave-active {
  transition:
    opacity 0.15s ease,
    transform 0.15s ease;
}
.select-drop-enter-from,
.select-drop-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
</style>
