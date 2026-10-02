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
        <h3 class="font-semibold text-lg mb-2">ModelesRegressionFacebooks</h3>
        <ul class="menu w-full">
          <li @click="useModelesRegressionFacebook.goToListView()">
            <span>
              <LinkIcon />
              View list of ModelesRegressionFacebook
            </span>
          </li>

          <li @click="useModelesRegressionFacebook.goToCreateFormView()">
            <span>
              <LinkIcon />
              Add new ModelesRegressionFacebook
            </span>
          </li>
        </ul>
      </div>
    </div>

    <h2 class="text-xl font-bold text-neutral">{{ $t('home.titles.views') }}</h2>
    <hr class="border-gray-200 mb-4" />
    <!-- Quick Actions -->
    <div class="grid grid-cols-1 md:grid-cols-4 gap-4 mb-8"></div>
  </div>
</template>

<script setup lang="ts">
import LinkIcon from '@/components/icons/LinkIcon.vue'
import { useDonneesFacebookBrutes } from '@/composables/useDonneesFacebookBrutes'
import { useDonneesFacebookEncodeds } from '@/composables/useDonneesFacebookEncodeds'
import { useModelesRegressionFacebooks } from '@/composables/useModelesRegressionFacebooks'

const useDonneesFacebookBrute = useDonneesFacebookBrutes()
const useDonneesFacebookEncoded = useDonneesFacebookEncodeds()
const useModelesRegressionFacebook = useModelesRegressionFacebooks()
</script>
