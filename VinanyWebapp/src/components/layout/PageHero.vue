<template>
  <!-- En-tête de page sur navy, comme les pages d'e-Fanamby -->
  <section class="page-hero on-navy">
    <div
      class="mx-auto max-w-7xl px-10"
      :class="[compact ? 'pb-16 pt-12' : 'pb-24 pt-16', centered ? 'text-center' : '']"
    >
      <div v-if="!centered && $slots.aside" class="grid grid-cols-12 items-start gap-12">
        <!-- Texte aligné sur le haut du formulaire, et qui le suit au défilement -->
        <div class="sticky top-[104px] pt-8" :class="asideWide ? 'col-span-5' : 'col-span-6'">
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
        <div :class="asideWide ? 'col-span-7' : 'col-span-6'">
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
