<template>
  <div class="space-y-12">
    <section
      class="on-navy bg-hero relative isolate overflow-hidden rounded-3xl px-6 py-10 text-white sm:px-10 sm:py-16 lg:rounded-2xl lg:px-16 lg:py-20"
    >
      <h1 class="text-h1">
        {{ $t('accueil.titre') }}<br />
        <span class="text-gradient-green">{{ $t('accueil.titreFin') }}</span>
      </h1>
      <p class="mt-6 max-w-xl text-body-lg text-white/75">{{ $t('accueil.texte') }}</p>
      <div class="mt-8 flex flex-col gap-3 xs:flex-row">
        <router-link to="/inscription" class="btn btn-primary btn-lg">
          {{ $t('compte.creer') }} <font-awesome-icon icon="arrow-up-right" />
        </router-link>
        <router-link to="/connexion" class="btn btn-outline btn-lg">
          {{ $t('compte.seConnecter') }}
        </router-link>
      </div>
    </section>

    <section>
      <h2 class="mb-6 text-h2">{{ $t('accueil.etapes') }}</h2>
      <ol class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <li v-for="etape in etapes" :key="etape.cle">
          <SectionCard class="h-full" :icon="etape.icone" :title="$t(`accueil.${etape.cle}.titre`)">
            <p class="text-sm">{{ $t(`accueil.${etape.cle}.texte`) }}</p>
          </SectionCard>
        </li>
      </ol>
    </section>
  </div>
</template>

<script setup lang="ts">
import SectionCard from '@/components/common/SectionCard.vue'

const etapes = [
  { cle: 'collecte', icone: 'fas fa-cloud-arrow-down' },
  { cle: 'entrainement', icone: 'fas fa-brain' },
  { cle: 'prediction', icone: 'fas fa-wand-magic-sparkles' },
  { cle: 'conseils', icone: 'fas fa-lightbulb' },
]
</script>
