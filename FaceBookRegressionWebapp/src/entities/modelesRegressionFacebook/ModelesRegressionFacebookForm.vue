<template>
  <div class="card bg-base-100">
    <div class="card-body">
      <form @submit.prevent="handleSubmit" class="grid grid-cols-1 w-7/12 gap-4 mx-auto">
        <!-- <form @submit.prevent="handleSubmit" class=""> -->
        <div class="grid grid-cols-1 gap-4">
          <!-- Nom modele -->
          <GenesisInput
            label="Nom modele"
            :violation="violations ? violations['nomModele'] : undefined"
            placeholder="Enter Nom modele"
            type="text"
            v-model="formModel.nomModele"
            :value="formModel.nomModele"
          />

          <!-- Type modele -->
          <GenesisInput
            label="Type modele"
            :violation="violations ? violations['typeModele'] : undefined"
            placeholder="Enter Type modele"
            type="text"
            v-model="formModel.typeModele"
            :value="formModel.typeModele"
          />

          <!-- Variable cible -->
          <GenesisInput
            label="Variable cible"
            :violation="violations ? violations['variableCible'] : undefined"
            placeholder="Enter Variable cible"
            type="text"
            v-model="formModel.variableCible"
            :value="formModel.variableCible"
          />

          <!-- Mse -->
          <GenesisInput
            label="Mse"
            :violation="violations ? violations['mse'] : undefined"
            placeholder="Enter Mse"
            type="number"
            v-model="formModel.mse"
            :value="formModel.mse"
          />

          <!-- R2 -->
          <GenesisInput
            label="R2"
            :violation="violations ? violations['r2'] : undefined"
            placeholder="Enter R2"
            type="number"
            v-model="formModel.r2"
            :value="formModel.r2"
          />

          <!-- Date entrainement -->
          <GenesisInput
            label="Date entrainement"
            :violation="violations ? violations['dateEntrainement'] : undefined"
            placeholder="Enter Date entrainement"
            type="datetime-local"
            v-model="formModel.dateEntrainement"
            :value="formModel.dateEntrainement"
          />

          <!-- Modele binaire -->
          <GenesisInput
            label="Modele binaire"
            :violation="violations ? violations['modeleBinaire'] : undefined"
            placeholder="Enter Modele binaire"
            type="file"
            v-model="formModel.modeleBinaire"
          />
          <img :src="modeleBinaireUrl" alt="No image" />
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
import { computed, ref } from 'vue'
import {
  ModelesRegressionFacebook,
  ModelesRegressionFacebookFormDTO,
} from '@/models/ModelesRegressionFacebookModel.ts'
import GenesisButton from '@/components/button/GenesisButton.vue'
import GenesisInput from '@/components/form/GenesisInput.vue'

const props = defineProps<{
  modelesRegressionFacebook?: ModelesRegressionFacebook
  violations?: Record<string, string> | null
  submitLabel?: string
}>()

const emit = defineEmits<{
  (e: 'submit', payload: Partial<ModelesRegressionFacebookFormDTO>): void
  (e: 'cancel', payload: Partial<ModelesRegressionFacebookFormDTO>): void
}>()

const modeleBinaireUrl = computed(() => {
  const modeleBinaire = formModel.value.modeleBinaire
  if (!modeleBinaire) return ''

  if (modeleBinaire instanceof File) {
    return URL.createObjectURL(modeleBinaire)
  }
  return 'data:image/png;base64,' + modeleBinaire
})

const formModel = ref<Partial<ModelesRegressionFacebookFormDTO>>({
  ...ModelesRegressionFacebookFormDTO.parse(props.modelesRegressionFacebook),
})

const fileToBase64 = (file: File): Promise<string> => {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => {
      if (typeof reader.result !== 'string') {
        reject(new Error('Unable to read the selected file'))
        return
      }
      const commaIndex = reader.result.indexOf(',')
      resolve(commaIndex >= 0 ? reader.result.substring(commaIndex + 1) : reader.result)
    }
    reader.onerror = () => {
      reject(reader.error ?? new Error('Unable to read the selected file'))
    }
    reader.readAsDataURL(file)
  })
}
async function handleSubmit() {
  const data: any = { ...formModel.value }
  Object.keys(data).forEach((key) => {
    if (data[key] === '' || data[key] === null || data[key] === undefined) {
      delete data[key]
    }
  })
  if (data.modeleBinaire instanceof File) {
    data.modeleBinaire = await fileToBase64(data.modeleBinaire)
  }

  emit('submit', data)
}

function cancelForm() {
  emit('cancel', formModel.value)
}
</script>
<style scoped></style>
