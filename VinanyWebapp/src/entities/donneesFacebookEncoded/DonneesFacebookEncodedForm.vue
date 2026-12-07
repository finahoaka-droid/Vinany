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
          <GenesisInput
            label="Contient lien externe"
            :violation="violations ? violations['contientLienExterne'] : undefined"
            placeholder="Enter Contient lien externe"
            type="number"
            v-model="formModel.contientLienExterne"
            :value="formModel.contientLienExterne"
          />

          <!-- Contient emoji -->
          <GenesisInput
            label="Contient emoji"
            :violation="violations ? violations['contientEmoji'] : undefined"
            placeholder="Enter Contient emoji"
            type="number"
            v-model="formModel.contientEmoji"
            :value="formModel.contientEmoji"
          />

          <!-- Contient question -->
          <GenesisInput
            label="Contient question"
            :violation="violations ? violations['contientQuestion'] : undefined"
            placeholder="Enter Contient question"
            type="number"
            v-model="formModel.contientQuestion"
            :value="formModel.contientQuestion"
          />

          <!-- Type post photo -->
          <GenesisInput
            label="Type post photo"
            :violation="violations ? violations['typePostPhoto'] : undefined"
            placeholder="Enter Type post photo"
            type="number"
            v-model="formModel.typePostPhoto"
            :value="formModel.typePostPhoto"
          />

          <!-- Type post album -->
          <GenesisInput
            label="Type post album"
            :violation="violations ? violations['typePostAlbum'] : undefined"
            placeholder="Enter Type post album"
            type="number"
            v-model="formModel.typePostAlbum"
            :value="formModel.typePostAlbum"
          />

          <!-- Type post video -->
          <GenesisInput
            label="Type post video"
            :violation="violations ? violations['typePostVideo'] : undefined"
            placeholder="Enter Type post video"
            type="number"
            v-model="formModel.typePostVideo"
            :value="formModel.typePostVideo"
          />

          <!-- Type post lien -->
          <GenesisInput
            label="Type post lien"
            :violation="violations ? violations['typePostLien'] : undefined"
            placeholder="Enter Type post lien"
            type="number"
            v-model="formModel.typePostLien"
            :value="formModel.typePostLien"
          />

          <!-- Type post evenement -->
          <GenesisInput
            label="Type post evenement"
            :violation="violations ? violations['typePostEvenement'] : undefined"
            placeholder="Enter Type post evenement"
            type="number"
            v-model="formModel.typePostEvenement"
            :value="formModel.typePostEvenement"
          />

          <!-- Ratio image -->
          <GenesisInput
            label="Ratio image"
            :violation="violations ? violations['ratioImage'] : undefined"
            placeholder="Enter Ratio image"
            type="number"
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

          <!-- Jour lundi -->
          <GenesisInput
            label="Jour lundi"
            :violation="violations ? violations['jourLundi'] : undefined"
            placeholder="Enter Jour lundi"
            type="number"
            v-model="formModel.jourLundi"
            :value="formModel.jourLundi"
          />

          <!-- Jour mardi -->
          <GenesisInput
            label="Jour mardi"
            :violation="violations ? violations['jourMardi'] : undefined"
            placeholder="Enter Jour mardi"
            type="number"
            v-model="formModel.jourMardi"
            :value="formModel.jourMardi"
          />

          <!-- Jour mercredi -->
          <GenesisInput
            label="Jour mercredi"
            :violation="violations ? violations['jourMercredi'] : undefined"
            placeholder="Enter Jour mercredi"
            type="number"
            v-model="formModel.jourMercredi"
            :value="formModel.jourMercredi"
          />

          <!-- Jour jeudi -->
          <GenesisInput
            label="Jour jeudi"
            :violation="violations ? violations['jourJeudi'] : undefined"
            placeholder="Enter Jour jeudi"
            type="number"
            v-model="formModel.jourJeudi"
            :value="formModel.jourJeudi"
          />

          <!-- Jour vendredi -->
          <GenesisInput
            label="Jour vendredi"
            :violation="violations ? violations['jourVendredi'] : undefined"
            placeholder="Enter Jour vendredi"
            type="number"
            v-model="formModel.jourVendredi"
            :value="formModel.jourVendredi"
          />

          <!-- Jour samedi -->
          <GenesisInput
            label="Jour samedi"
            :violation="violations ? violations['jourSamedi'] : undefined"
            placeholder="Enter Jour samedi"
            type="number"
            v-model="formModel.jourSamedi"
            :value="formModel.jourSamedi"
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
  DonneesFacebookEncoded,
  DonneesFacebookEncodedFormDTO,
} from '@/models/DonneesFacebookEncodedModel.ts'
import GenesisButton from '@/components/button/GenesisButton.vue'
import GenesisInput from '@/components/form/GenesisInput.vue'

const props = defineProps<{
  donneesFacebookEncoded?: DonneesFacebookEncoded
  violations?: Record<string, string> | null
  submitLabel?: string
}>()

const emit = defineEmits<{
  (e: 'submit', payload: Partial<DonneesFacebookEncodedFormDTO>): void
  (e: 'cancel', payload: Partial<DonneesFacebookEncodedFormDTO>): void
}>()

const formModel = ref<Partial<DonneesFacebookEncodedFormDTO>>({
  ...DonneesFacebookEncodedFormDTO.parse(props.donneesFacebookEncoded),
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
