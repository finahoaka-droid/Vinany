<template>
  <div class="w-full">
    <!-- Header -->
    <div class="flex items-center justify-between mb-6">
      <h3 class="text-xl font-semibold text-base-content">
        ModelesClassificationFacebook /
        <span class="text-base-content/50 font-normal">{{ $t('entity.update.nav') }}</span>
      </h3>
      <GenesisButton
        :title="$t('button.backToListDescription')"
        @click="goToListView"
        class="btn-secondary"
      >
        <LeftArrowIcon />
        {{ $t('button.backToList') }}
      </GenesisButton>
    </div>

    <!-- Form -->
    <div v-if="entity">
      <modeles-classification-facebook-form
        :modelesClassificationFacebook="entity"
        :violations="violations"
        :submit-label="$t('entity.update.submitLabel', { entity: 'ModelesClassificationFacebook' })"
        @submit="updateHandler"
        @cancel="cancelHandler"
      />
    </div>

    <!-- Alert -->
    <AlertPopup
      :message="message ?? undefined"
      title="Error 500"
      :visible="alertPopup"
      @close="closePopup"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import ModelesClassificationFacebookForm from '@/entities/modelesClassificationFacebook/ModelesClassificationFacebookForm.vue'
import AlertPopup from '@/components/popup/AlertPopup.vue'
import { useModelesClassificationFacebooks } from '@/composables/useModelesClassificationFacebooks'
import {
  ModelesClassificationFacebook,
  ModelesClassificationFacebookFormDTO,
} from '@/models/ModelesClassificationFacebookModel'
import { usePopup } from '@/composables/usePopup'
import GenesisButton from '@/components/button/GenesisButton.vue'
import LeftArrowIcon from '@/components/icons/LeftArrowIcon.vue'
import { useFreezeScreenStore } from '@/stores/useFreezeScreenStore'

const route = useRoute()
const pathId = Number(route.params.id)
const { closePopup, openPopup, visible: alertPopup } = usePopup()
const {
  getModelesClassificationFacebookById,
  goToListView,
  updateModelesClassificationFacebook,
  viewModelesClassificationFacebook,
  message,
} = useModelesClassificationFacebooks()
const entity = ref<ModelesClassificationFacebook | null>(null)
const freezeStore = useFreezeScreenStore()

const violations = ref<Record<string, string> | null>(null)

const updateHandler = async (formDTO: Partial<ModelesClassificationFacebookFormDTO>) => {
  freezeStore.freeze('Updating modelesClassificationFacebook ' + pathId + ' ...')
  try {
    const data = await updateModelesClassificationFacebook(pathId, formDTO)
    if (data && !message.value) viewModelesClassificationFacebook(data)
    else throw new Error(String(message.value))
  } catch (error: unknown) {
    console.error(error)
  } finally {
    freezeStore.unfreeze()
  }
}

const cancelHandler = () => {
  if (entity.value) {
    viewModelesClassificationFacebook(entity.value)
  }
}

onMounted(async () => {
  const result = await getModelesClassificationFacebookById(pathId)
  if (result.data) {
    entity.value = result.data
  } else {
    openPopup()
  }
})
</script>
<style scoped></style>
