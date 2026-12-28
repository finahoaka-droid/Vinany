<template>
  <div>
    <span v-if="pill" class="live-pill">{{ pill }}</span>
    <p v-else-if="pretitle" class="pretitle text-green">{{ pretitle }}</p>
    <h1 class="mt-4 text-[72px] font-bold leading-[1.02] tracking-tight text-white">
      {{ title
      }}<template v-if="highlight"
        ><br /><span class="text-green">{{ highlight }}</span></template
      >
    </h1>
    <p
      v-if="subtitle"
      class="mt-6 text-body-lg text-white/85"
      :class="centered ? 'mx-auto max-w-2xl' : 'max-w-xl'"
    >
      {{ subtitle }}
    </p>
    <div v-if="$slots.default" class="mt-8"><slot /></div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  pretitle?: string
  /** Pastille verte à la place du surtitre */
  pill?: string
  title: string
  highlight?: string
  subtitle?: string
  centered?: boolean
}>()
</script>
