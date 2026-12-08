<template>
  <div class="w-full">
    <div class="mb-6 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
      <h3 class="text-2xl font-bold tracking-tight text-base-content sm:text-3xl">
        {{ $t('entity.nav', { entity: 'ModelesClassificationFacebook' }) }}
        <span class="text-base-content/50 font-normal">{{ $t('entity.create.nav') }}</span>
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

    <modeles-classification-facebook-form
      :submit-label="$t('entity.create.submitLabel', { entity: 'ModelesClassificationFacebook' })"
      :violations="violations"
      @submit="createHandler"
      @cancel="goToListView"
    />

    <AlertPopup
      :message="message ?? undefined"
      title="Error"
      :visible="alertPopup"
      @close="closePopup"
    />
  </div>
</template>

<script setup lang="ts">
import ModelesClassificationFacebookForm from '@/entities/modelesClassificationFacebook/ModelesClassificationFacebookForm.vue'
import AlertPopup from '@/components/popup/AlertPopup.vue'
import GenesisButton from '@/components/button/GenesisButton.vue'
import LeftArrowIcon from '@/components/icons/LeftArrowIcon.vue'
import { ModelesClassificationFacebookFormDTO } from '@/models/ModelesClassificationFacebookModel'
import { useModelesClassificationFacebooks } from '@/composables/useModelesClassificationFacebooks'
import { usePopup } from '@/composables/usePopup'
import { useFreezeScreenStore } from '@/stores/useFreezeScreenStore'
import { ref } from 'vue'

const {
  createModelesClassificationFacebook,
  goToListView,
  message,
  viewModelesClassificationFacebook,
} = useModelesClassificationFacebooks()
const { openPopup, closePopup, visible: alertPopup } = usePopup()
const freezeStore = useFreezeScreenStore()
const violations = ref<Record<string, string> | null>(null)

const createHandler = async (formDTO: Partial<ModelesClassificationFacebookFormDTO>) => {
  freezeStore.freeze('Creating a new ModelesClassificationFacebook ...')
  try {
    const { data, errors } = await createModelesClassificationFacebook(formDTO)
    if (errors) {
      violations.value = errors
    }
    if (data) {
      viewModelesClassificationFacebook(data)
      return
    }
    throw new Error(message.value || 'Creation failed without an error message from the API.')
  } catch (error: unknown) {
    console.error('Error creating modelesClassificationFacebook:', error)
    openPopup()
  } finally {
    freezeStore.unfreeze()
  }
}
</script>
<style scoped></style>
