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

          <!-- Variable cible -->
          <GenesisInput
            label="Variable cible"
            :violation="violations ? violations['variableCible'] : undefined"
            placeholder="Entrer la variable cible"
            type="text"
            v-model="formModel.variableCible"
            :value="formModel.variableCible"
          />

          <!-- Accuracy -->
          <GenesisInput
            label="Accuracy"
            :violation="violations ? violations['accuracy'] : undefined"
            placeholder="Entrer l'accuracy (ex: 0.85)"
            type="number"
            v-model="formModel.accuracy"
            :value="formModel.accuracy"
          />

          <!-- Date entrainement -->
          <GenesisInput
            label="Date entraînement"
            :violation="violations ? violations['dateEntrainement'] : undefined"
            placeholder="Entrer la date d'entraînement"
            type="datetime-local"
            v-model="formModel.dateEntrainement"
            :value="formModel.dateEntrainement"
          />

          <!-- Modele binaire -->
          <GenesisInput
            label="Modèle binaire"
            :violation="violations ? violations['modeleBinaire'] : undefined"
            placeholder="Sélectionner le modèle binaire"
            type="file"
            v-model="formModel.modeleBinaire"
          />
          <img v-if="modeleBinaireUrl" :src="modeleBinaireUrl" alt="Modèle binaire" />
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

const modeleBinaireUrl = computed(() => {
  const modeleBinaire = formModel.value.modeleBinaire
  if (!modeleBinaire) return ''

  if (modeleBinaire instanceof File) {
    return URL.createObjectURL(modeleBinaire)
  }
  return 'data:image/png;base64,' + modeleBinaire
})

const formModel = ref<Partial<ModelesClassificationFacebookFormDTO>>({
  ...ModelesClassificationFacebookFormDTO.parse(props.modelesClassificationFacebook),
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
