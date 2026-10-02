<template>
  <div class="card bg-base-100">
    <div class="card-body">
      <form @submit.prevent="handleSubmit" class="grid grid-cols-1 w-7/12 gap-4 mx-auto">
        <!-- <form @submit.prevent="handleSubmit" class=""> -->
        <div class="grid grid-cols-1 gap-4">
          <!-- Longueur message -->
          <GenesisInput
            label="Longueur message"
            :violation="violations ? violations['longueurMessage'] : undefined"
            placeholder="Enter Longueur message"
            type="number"
            v-model="formModel.longueurMessage"
            :value="formModel.longueurMessage"
          />

          <!-- Nb hashtags -->
          <GenesisInput
            label="Nb hashtags"
            :violation="violations ? violations['nbHashtags'] : undefined"
            placeholder="Enter Nb hashtags"
            type="number"
            v-model="formModel.nbHashtags"
            :value="formModel.nbHashtags"
          />

          <!-- Nb tags -->
          <GenesisInput
            label="Nb tags"
            :violation="violations ? violations['nbTags'] : undefined"
            placeholder="Enter Nb tags"
            type="number"
            v-model="formModel.nbTags"
            :value="formModel.nbTags"
          />

          <!-- Contient lien externe -->
          <label class="flex items-center gap-2">
            <input type="checkbox" class="checkbox" v-model="formModel.contientLienExterne" />
            <span>Contient lien externe</span>
          </label>

          <!-- Contient emoji -->
          <label class="flex items-center gap-2">
            <input type="checkbox" class="checkbox" v-model="formModel.contientEmoji" />
            <span>Contient emoji</span>
          </label>

          <!-- Contient question -->
          <label class="flex items-center gap-2">
            <input type="checkbox" class="checkbox" v-model="formModel.contientQuestion" />
            <span>Contient question</span>
          </label>

          <!-- Type post -->
          <GenesisInput
            label="Type post"
            :violation="violations ? violations['typePost'] : undefined"
            placeholder="Enter Type post"
            type="text"
            v-model="formModel.typePost"
            :value="formModel.typePost"
          />

          <!-- Ratio image -->
          <GenesisInput
            label="Ratio image"
            :violation="violations ? violations['ratioImage'] : undefined"
            placeholder="Enter Ratio image"
            type="text"
            v-model="formModel.ratioImage"
            :value="formModel.ratioImage"
          />

          <!-- Nb photos album -->
          <GenesisInput
            label="Nb photos album"
            :violation="violations ? violations['nbPhotosAlbum'] : undefined"
            placeholder="Enter Nb photos album"
            type="number"
            v-model="formModel.nbPhotosAlbum"
            :value="formModel.nbPhotosAlbum"
          />

          <!-- Duree video -->
          <GenesisInput
            label="Duree video"
            :violation="violations ? violations['dureeVideo'] : undefined"
            placeholder="Enter Duree video"
            type="number"
            v-model="formModel.dureeVideo"
            :value="formModel.dureeVideo"
          />

          <!-- Longueur titre video -->
          <GenesisInput
            label="Longueur titre video"
            :violation="violations ? violations['longueurTitreVideo'] : undefined"
            placeholder="Enter Longueur titre video"
            type="number"
            v-model="formModel.longueurTitreVideo"
            :value="formModel.longueurTitreVideo"
          />

          <!-- Jour semaine -->
          <GenesisInput
            label="Jour semaine"
            :violation="violations ? violations['jourSemaine'] : undefined"
            placeholder="Enter Jour semaine"
            type="text"
            v-model="formModel.jourSemaine"
            :value="formModel.jourSemaine"
          />

          <!-- Heure publication -->
          <GenesisInput
            label="Heure publication"
            :violation="violations ? violations['heurePublication'] : undefined"
            placeholder="Enter Heure publication"
            type="number"
            v-model="formModel.heurePublication"
            :value="formModel.heurePublication"
          />

          <!-- Jours depuis dernier post -->
          <GenesisInput
            label="Jours depuis dernier post"
            :violation="violations ? violations['joursDepuisDernierPost'] : undefined"
            placeholder="Enter Jours depuis dernier post"
            type="number"
            v-model="formModel.joursDepuisDernierPost"
            :value="formModel.joursDepuisDernierPost"
          />

          <!-- Nb posts7j -->
          <GenesisInput
            label="Nb posts7j"
            :violation="violations ? violations['nbPosts7j'] : undefined"
            placeholder="Enter Nb posts7j"
            type="number"
            v-model="formModel.nbPosts7j"
            :value="formModel.nbPosts7j"
          />

          <!-- Nb posts30j -->
          <GenesisInput
            label="Nb posts30j"
            :violation="violations ? violations['nbPosts30j'] : undefined"
            placeholder="Enter Nb posts30j"
            type="number"
            v-model="formModel.nbPosts30j"
            :value="formModel.nbPosts30j"
          />

          <!-- Vues -->
          <GenesisInput
            label="Vues"
            :violation="violations ? violations['vues'] : undefined"
            placeholder="Enter Vues"
            type="number"
            v-model="formModel.vues"
            :value="formModel.vues"
          />

          <!-- Reactions -->
          <GenesisInput
            label="Reactions"
            :violation="violations ? violations['reactions'] : undefined"
            placeholder="Enter Reactions"
            type="number"
            v-model="formModel.reactions"
            :value="formModel.reactions"
          />

          <!-- Commentaires -->
          <GenesisInput
            label="Commentaires"
            :violation="violations ? violations['commentaires'] : undefined"
            placeholder="Enter Commentaires"
            type="number"
            v-model="formModel.commentaires"
            :value="formModel.commentaires"
          />

          <!-- Date insertion -->
          <GenesisInput
            label="Date insertion"
            :violation="violations ? violations['dateInsertion'] : undefined"
            placeholder="Enter Date insertion"
            type="datetime-local"
            v-model="formModel.dateInsertion"
            :value="formModel.dateInsertion"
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
  DonneesFacebookBrute,
  DonneesFacebookBruteFormDTO,
} from '@/models/DonneesFacebookBruteModel.ts'
import GenesisButton from '@/components/button/GenesisButton.vue'
import GenesisInput from '@/components/form/GenesisInput.vue'

const props = defineProps<{
  donneesFacebookBrute?: DonneesFacebookBrute
  violations?: Record<string, string> | null
  submitLabel?: string
}>()

const emit = defineEmits<{
  (e: 'submit', payload: Partial<DonneesFacebookBruteFormDTO>): void
  (e: 'cancel', payload: Partial<DonneesFacebookBruteFormDTO>): void
}>()

const formModel = ref<Partial<DonneesFacebookBruteFormDTO>>({
  ...DonneesFacebookBruteFormDTO.parse(props.donneesFacebookBrute),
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

  emit('submit', data)
}

function cancelForm() {
  emit('cancel', formModel.value)
}
</script>
<style scoped></style>
