<template>
  <!--
    En-tête « formulaire » : un grand bloc, avec à gauche un texte court
    (surtitre, titre, une phrase, deux repères) et à droite le formulaire
    dans sa propre carte, centrés l'un par rapport à l'autre.
  -->
  <section class="page-hero on-navy hero-plein">
    <div class="mx-auto w-full max-w-7xl px-5 sm:px-8 lg:px-10 pb-12 pt-8 lg:pb-20 lg:pt-12">
      <div
        class="form-shell grid gap-8 p-4 sm:p-6 lg:grid-cols-12 lg:gap-10 lg:p-10"
        :class="alignTop ? 'items-start' : 'items-center'"
      >
        <!-- Texte court -->
        <div
          class="px-2 pt-2 sm:px-4 lg:col-span-5 lg:px-6 lg:pt-0"
          :class="alignTop ? 'lg:sticky lg:top-[112px] lg:pt-8' : ''"
        >
          <p v-if="pretitle" class="pretitle text-green">{{ pretitle }}</p>
          <h1 class="mt-3 text-h2 text-white">
            {{ title
            }}<template v-if="highlight"
              ><br /><span class="text-green">{{ highlight }}</span></template
            >
          </h1>
          <p v-if="subtitle" class="mt-5 max-w-sm text-body text-white/85">{{ subtitle }}</p>

          <ul v-if="infos?.length" class="mt-8 grid gap-5 sm:grid-cols-2 lg:mt-10 lg:grid-cols-1">
            <li v-for="info in infos" :key="info.label" class="flex items-center gap-4">
              <span
                class="grid h-11 w-11 shrink-0 place-items-center rounded-lg bg-green text-lg text-navy"
              >
                <font-awesome-icon :icon="info.icon" />
              </span>
              <span>
                <span class="block text-small text-white/70">{{ info.label }}</span>
                <span class="block text-body font-semibold text-white">{{ info.value }}</span>
              </span>
            </li>
          </ul>

          <div v-if="$slots.side" class="mt-10"><slot name="side" /></div>
        </div>

        <!-- Formulaire dans sa carte -->
        <div class="form-card p-5 sm:p-8 lg:col-span-7">
          <slot />
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
defineProps<{
  pretitle?: string
  title: string
  highlight?: string
  subtitle?: string
  /** Deux ou trois repères courts sous le texte (icône, libellé, valeur) */
  infos?: { icon: string; label: string; value: string }[]
  /** Texte calé en haut, au niveau du début du formulaire (formulaires longs) */
  alignTop?: boolean
}>()
</script>
