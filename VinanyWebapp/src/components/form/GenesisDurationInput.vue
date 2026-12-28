<template>
  <!--
    Durée saisie en minutes:secondes (ex. 1:30), envoyée en secondes (90).
    On accepte aussi « 90 » (secondes) ou « 1:30 », « 01:30 », « 1 min 30 ».
  -->
  <div class="flex w-auto flex-col items-start">
    <label v-if="label" :for="id" class="label font-medium text-neutral">{{ label }}</label>
    <input
      :id="id"
      v-model="texte"
      type="text"
      inputmode="numeric"
      class="input w-full"
      :class="{ 'border-error': erreur }"
      placeholder="mm:ss"
      autocomplete="off"
      @blur="valider"
      @keydown.enter.prevent="valider"
    />
    <p v-if="erreur" class="mt-1 text-small text-alert">{{ erreur }}</p>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'

const props = defineProps<{
  label?: string
  /** Durée en secondes */
  modelValue?: number | null
}>()
const emit = defineEmits<{ (e: 'update:modelValue', v: number): void }>()

const id = 'duree-' + Math.random().toString(36).slice(2, 8)
const texte = ref('')
const erreur = ref('')

/** 90 → « 1:30 » */
function formater(sec: number | null | undefined): string {
  if (sec == null || Number.isNaN(sec)) return ''
  const m = Math.floor(sec / 60)
  const s = Math.round(sec % 60)
  return `${m}:${String(s).padStart(2, '0')}`
}

/** « 1:30 », « 01:30 », « 1 min 30 », « 90 » → secondes, ou null si illisible */
function lire(v: string): number | null {
  const t = v.trim().toLowerCase().replace(/\s+/g, ' ')
  if (!t) return null
  let m = t.match(/^(\d{1,3})\s*[:'m]\s*(?:in)?\s*(\d{1,2})?\s*(?:s|sec|")?$/)
  if (m) {
    const sec = m[2] ? Number(m[2]) : 0
    if (sec > 59) return null
    return Number(m[1]) * 60 + sec
  }
  m = t.match(/^(\d{1,5})\s*(?:s|sec)?$/)
  return m ? Number(m[1]) : null
}

function valider() {
  const sec = lire(texte.value)
  if (sec === null || sec < 1) {
    erreur.value = 'Format attendu : minutes:secondes, par exemple 1:30'
    return
  }
  erreur.value = ''
  texte.value = formater(sec)
  if (sec !== props.modelValue) emit('update:modelValue', sec)
}

watch(
  () => props.modelValue,
  (v) => {
    if (lire(texte.value) !== v) texte.value = formater(v)
  },
  { immediate: true },
)
</script>
