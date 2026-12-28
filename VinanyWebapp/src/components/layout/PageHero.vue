<template>
  <!-- En-tête de page sur navy, comme les pages d'e-Fanamby -->
  <section class="page-hero on-navy">
    <div
      class="mx-auto max-w-7xl px-5 sm:px-8 lg:px-10"
      :class="[
        compact ? 'pb-12 pt-10 lg:pb-16 lg:pt-12' : 'pb-16 pt-10 lg:pb-24 lg:pt-16',
        centered ? 'text-center' : '',
      ]"
    >
      <div
        v-if="!centered && $slots.aside"
        class="grid gap-10 lg:grid-cols-12 lg:items-start lg:gap-12"
      >
        <!-- Texte aligné sur le haut du formulaire, et qui le suit au défilement -->
        <div
          class="lg:sticky lg:top-[104px] lg:pt-8"
          :class="asideWide ? 'lg:col-span-5' : 'lg:col-span-6'"
        >
          <HeroText
            :pretitle="pretitle"
            :pill="pill"
            :title="title"
            :highlight="highlight"
            :subtitle="subtitle"
          >
            <slot />
          </HeroText>
        </div>
        <div :class="asideWide ? 'lg:col-span-7' : 'lg:col-span-6'">
          <slot name="aside" />
        </div>
      </div>

      <div v-else :class="centered ? 'mx-auto max-w-3xl' : ''">
        <HeroText
          :pretitle="pretitle"
          :pill="pill"
          :title="title"
          :highlight="highlight"
          :subtitle="subtitle"
          :centered="centered"
        >
          <slot />
        </HeroText>
      </div>

      <div v-if="$slots.below" class="mt-12">
        <slot name="below" />
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import HeroText from '@/components/layout/HeroText.vue'

withDefaults(
  defineProps<{
    pretitle?: string
    pill?: string
    title: string
    /** Seconde ligne du titre, en vert */
    highlight?: string
    subtitle?: string
    centered?: boolean
    compact?: boolean
    /** Colonne de droite plus large (formulaires) */
    asideWide?: boolean
  }>(),
  { centered: false, compact: false, asideWide: false },
)
</script>
