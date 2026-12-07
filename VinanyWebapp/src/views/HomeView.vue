<template>
  <div class="w-full">
    <!-- Header -->
    <div class="items-center mb-6">
      <h2 class="text-xl font-bold text-primary">{{ $t('home.greetDeveloper') }}</h2>
      <span class="text-gray-500">{{ $t('home.welcome') }}</span>
    </div>

    <h2 class="text-xl font-bold text-neutral">{{ $t('home.titles.entities') }}</h2>
    <hr class="border-gray-200 mb-4" />
    <!-- Quick Actions -->
    <div class="grid grid-cols-1 md:grid-cols-4 gap-4 mb-8">
      <div
        class="p-4 bg-base-100 shadow-md rounded-xl flex flex-col border border-gray-200 items-start"
      >
        <h3 class="font-semibold text-lg mb-2">DonneesFacebookBrutes</h3>
        <ul class="menu w-full">
          <li @click="useDonneesFacebookBrute.goToListView()">
            <span>
              <LinkIcon />
              View list of DonneesFacebookBrute
            </span>
          </li>

          <li @click="useDonneesFacebookBrute.goToCreateFormView()">
            <span>
              <LinkIcon />
              Add new DonneesFacebookBrute
            </span>
          </li>
        </ul>
      </div>
      <div
        class="p-4 bg-base-100 shadow-md rounded-xl flex flex-col border border-gray-200 items-start"
      >
        <h3 class="font-semibold text-lg mb-2">DonneesFacebookEncodeds</h3>
        <ul class="menu w-full">
          <li @click="useDonneesFacebookEncoded.goToListView()">
            <span>
              <LinkIcon />
              View list of DonneesFacebookEncoded
            </span>
          </li>

          <li @click="useDonneesFacebookEncoded.goToCreateFormView()">
            <span>
              <LinkIcon />
              Add new DonneesFacebookEncoded
            </span>
          </li>
        </ul>
      </div>
      <div
        class="p-4 bg-base-100 shadow-md rounded-xl flex flex-col border border-gray-200 items-start"
      >
        <h3 class="font-semibold text-lg mb-2">ModelesClassificationFacebooks</h3>
        <ul class="menu w-full">
          <li @click="useModelesClassificationFacebook.goToListView()">
            <span>
              <LinkIcon />
              View list of ModelesClassificationFacebook
            </span>
          </li>

          <li @click="useModelesClassificationFacebook.goToCreateFormView()">
            <span>
              <LinkIcon />
              Add new ModelesClassificationFacebook
            </span>
          </li>
        </ul>
      </div>
    </div>

    <h2 class="text-xl font-bold text-neutral">{{ $t('home.titles.views') }}</h2>
    <hr class="border-gray-200 mb-4" />
    <!-- Quick Actions -->
    <div class="grid grid-cols-1 md:grid-cols-4 gap-4 mb-8">
      <div
        class="p-4 bg-base-100 shadow-md rounded-xl flex flex-col border border-gray-200 items-start hover:border-primary/50 transition-colors"
      >
        <div class="flex items-center gap-2 mb-2">
          <i class="fab fa-facebook text-primary text-xl"></i>
          <h3 class="font-semibold text-lg">Collecte Facebook</h3>
        </div>
        <p class="text-xs text-base-content/70 mb-3">
          Extraire les publications Facebook par période, calculer les métriques et suivre la
          progression en direct.
        </p>
        <ul class="menu w-full p-0">
          <li>
            <router-link to="/collecte" class="text-primary font-medium">
              <LinkIcon />
              Lancer une collecte Facebook
            </router-link>
          </li>
        </ul>
      </div>

      <div
        class="p-4 bg-base-100 shadow-md rounded-xl flex flex-col border border-gray-200 items-start hover:border-secondary/50 transition-colors"
      >
        <div class="flex items-center gap-2 mb-2">
          <i class="fas fa-brain text-secondary text-xl"></i>
          <h3 class="font-semibold text-lg">Entraînement Weka</h3>
        </div>
        <p class="text-xs text-base-content/70 mb-3">
          Entraîner les modèles de classification (J48, Random Forest), évaluer par validation
          croisée et stocker en base.
        </p>
        <ul class="menu w-full p-0">
          <li>
            <router-link to="/entrainement" class="text-secondary font-medium">
              <LinkIcon />
              Lancer l'entraînement des modèles
            </router-link>
          </li>
        </ul>
      </div>

      <div
        class="p-4 bg-base-100 shadow-md rounded-xl flex flex-col border border-gray-200 items-start hover:border-accent/50 transition-colors"
      >
        <div class="flex items-center gap-2 mb-2">
          <i class="fas fa-wand-magic-sparkles text-accent text-xl"></i>
          <h3 class="font-semibold text-lg">Simulation & Prédiction</h3>
        </div>
        <p class="text-xs text-base-content/70 mb-3">
          Simuler une publication Facebook et prédire son impact (réactions, commentaires, vues) via
          les modèles Weka.
        </p>
        <ul class="menu w-full p-0">
          <li>
            <router-link to="/simulation" class="text-accent font-medium">
              <LinkIcon />
              Prédire l'impact d'un post
            </router-link>
          </li>
        </ul>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import LinkIcon from '@/components/icons/LinkIcon.vue'
import { useDonneesFacebookBrutes } from '@/composables/useDonneesFacebookBrutes'
import { useDonneesFacebookEncodeds } from '@/composables/useDonneesFacebookEncodeds'
import { useModelesClassificationFacebooks } from '@/composables/useModelesClassificationFacebooks'

const useDonneesFacebookBrute = useDonneesFacebookBrutes()
const useDonneesFacebookEncoded = useDonneesFacebookEncodeds()
const useModelesClassificationFacebook = useModelesClassificationFacebooks()
</script>
