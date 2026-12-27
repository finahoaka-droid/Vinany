<template>
  <div class="card bg-base-100">
    <div class="card-body">
      <form @submit.prevent="handleSubmit" class="grid grid-cols-1 w-7/12 gap-4 mx-auto">
        <div class="grid grid-cols-1 gap-4">
          <!-- Nom modele -->
          <GenesisInput
            label="Nom modèle"
            :violation="violations ? violations['nomModele'] : undefined"
            placeholder="Entrer le nom du modèle"
            type="text"
            v-model="formModel.nomModele"
            :value="formModel.nomModele"
          />
        </div>

        <!-- Action buttons -->
        <div class="flex justify-end gap-3 mt-6">
          <GenesisButton
            type="submit"
            class="btn btn-primary text-primary-content"
            :label="submitLabel"
          />
          <GenesisButton
            @click="cancelForm"
            class="btn btn-outline btn-error"
            :label="$t('button.cancel')"
          />
        </div>
      </form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import {
  ModelesClassificationFacebook,
  ModelesClassificationFacebookFormDTO,
} from '@/models/ModelesClassificationFacebookModel'
import GenesisButton from '@/components/button/GenesisButton.vue'
import GenesisInput from '@/components/form/GenesisInput.vue'

const props = defineProps<{
  modelesClassificationFacebook?: ModelesClassificationFacebook
  violations?: Record<string, string> | null
  submitLabel?: string
}>()

const emit = defineEmits<{
  (e: 'submit', payload: Partial<ModelesClassificationFacebookFormDTO>): void
  (e: 'cancel', payload: Partial<ModelesClassificationFacebookFormDTO>): void
}>()

const formModel = ref<Partial<ModelesClassificationFacebookFormDTO>>({
  ...ModelesClassificationFacebookFormDTO.parse(props.modelesClassificationFacebook),
})

/** Les autres valeurs viennent de l'entraînement et ne se modifient pas. */
function handleSubmit() {
  emit('submit', { nomModele: formModel.value.nomModele })
}

function cancelForm() {
  emit('cancel', formModel.value)
}
</script>
<style scoped></style>
