<template>
  <div class="w-full">
    <!-- Header -->
    <div class="mb-6 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
      <h3 class="text-2xl font-bold tracking-tight text-base-content sm:text-3xl">
        {{ $t('entity.nav', { entity: 'ModelesClassificationFacebook' }) }}
        <span class="text-base-content/50 font-normal">{{ $t('entity.details.nav') }}</span>
      </h3>

      <!-- Back button -->
      <GenesisButton
        :title="$t('button.backToListDescription')"
        @click="goToListView"
        class="btn-secondary"
      >
        <LeftArrowIcon />
        {{ $t('button.backToList') }}
      </GenesisButton>
    </div>
    <!-- Entity details -->
    <ModelesClassificationFacebookDetails v-if="entity" :modelesClassificationFacebook="entity" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import ModelesClassificationFacebookDetails from '@/entities/modelesClassificationFacebook/ModelesClassificationFacebookDetails.vue'
import { useModelesClassificationFacebooks } from '@/composables/useModelesClassificationFacebooks'
import { ModelesClassificationFacebook } from '@/models/ModelesClassificationFacebookModel'
import GenesisButton from '@/components/button/GenesisButton.vue'
import LeftArrowIcon from '@/components/icons/LeftArrowIcon.vue'

const route = useRoute()
const pathId = Number(route.params.id)
const { getModelesClassificationFacebookById, goToListView } = useModelesClassificationFacebooks()
const entity = ref<ModelesClassificationFacebook | null>(null)

onMounted(async () => {
  const result = await getModelesClassificationFacebookById(pathId)
  entity.value = result.data || null
})
</script>
<style scoped></style>
