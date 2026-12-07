<template>
  <div class="card bg-base-100">
    <div class="card-body">
      <div v-if="modelesClassificationFacebook">
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label for="modelesClassificationFacebookId" class="block text-sm font-medium mb-1"
              >Id</label
            >
            <div
              id="modelesClassificationFacebookId"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                modelesClassificationFacebook.id
                  ? $n(modelesClassificationFacebook.id, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label
              for="modelesClassificationFacebookNomModele"
              class="block text-sm font-medium mb-1"
              >Nom modèle</label
            >
            <div
              id="modelesClassificationFacebookNomModele"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{ modelesClassificationFacebook.nomModele ?? '' }}</span>
            </div>
          </div>
          <div>
            <label
              for="modelesClassificationFacebookVariableCible"
              class="block text-sm font-medium mb-1"
              >Variable cible</label
            >
            <div
              id="modelesClassificationFacebookVariableCible"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{ modelesClassificationFacebook.variableCible ?? '' }}</span>
            </div>
          </div>
          <div>
            <label
              for="modelesClassificationFacebookAccuracy"
              class="block text-sm font-medium mb-1"
              >Accuracy</label
            >
            <div
              id="modelesClassificationFacebookAccuracy"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                modelesClassificationFacebook.accuracy != null
                  ? $n(modelesClassificationFacebook.accuracy, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label
              for="modelesClassificationFacebookDateEntrainement"
              class="block text-sm font-medium mb-1"
              >Date entraînement</label
            >
            <div
              id="modelesClassificationFacebookDateEntrainement"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                modelesClassificationFacebook.dateEntrainement
                  ? formatDate(modelesClassificationFacebook.dateEntrainement)
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label
              for="modelesClassificationFacebookModeleBinaire"
              class="block text-sm font-medium mb-1"
              >Modèle binaire</label
            >
            <div
              id="modelesClassificationFacebookModeleBinaire"
              class="input w-full bg-base-100 cursor-default"
            >
              <img
                :src="getUrl(modelesClassificationFacebook.modeleBinaire)"
                alt="Modèle binaire"
                class="max-h-full max-w-full"
              />
            </div>
          </div>
        </div>
        <div class="flex justify-end gap-3 mt-6">
          <GenesisButton
            @click="goToUpdateFormView(modelesClassificationFacebook)"
            class="btn btn-outline btn-neutral"
          >
            <EditIcon class="mr-2" />
            <span>{{ $t('button.update') }}</span>
          </GenesisButton>
          <GenesisButton
            @click="openDeletePopup(modelesClassificationFacebook)"
            class="btn-outline btn-error hover:text-white"
          >
            <TrashIcon class="mr-2" />
            <span>{{ $t('button.delete') }}</span>
          </GenesisButton>
        </div>
      </div>
    </div>
  </div>
  <DeleteConfirmationPopup
    :visible="deletePopup"
    :message="`Êtes-vous sûr de vouloir supprimer ce modèle de classification (${modelesClassificationFacebook?.id}) ?`"
    subMessage="Cette action est irréversible."
    @confirm="confirmDelete"
    @cancel="closePopup"
  />
</template>

<script setup lang="ts">
import type { PropType } from 'vue'
import { getUrl } from '@/composables/useImage'
import type { ModelesClassificationFacebook } from '@/models/ModelesClassificationFacebookModel'
import GenesisButton from '@/components/button/GenesisButton.vue'
import { usePopup } from '@/composables/usePopup'
import { useModelesClassificationFacebooks } from '@/composables/useModelesClassificationFacebooks'
import DeleteConfirmationPopup from '@/components/popup/DeleteConfirmationPopup.vue'
import TrashIcon from '@/components/icons/TrashIcon.vue'
import EditIcon from '@/components/icons/EditIcon.vue'
import { useDateFormat } from '@/composables/useDateFormat'

const props = defineProps({
  modelesClassificationFacebook: {
    type: Object as PropType<ModelesClassificationFacebook>,
    required: true,
  },
})
// Stores
const { closePopup, openPopup, visible: deletePopup } = usePopup(false)
const { deleteModelesClassificationFacebook, goToListView, goToUpdateFormView } =
  useModelesClassificationFacebooks()

// Methods
const openDeletePopup = (entity: ModelesClassificationFacebook) => {
  if (!entity) return
  openPopup()
}

const confirmDelete = async () => {
  const { success, error } = await deleteModelesClassificationFacebook(
    props.modelesClassificationFacebook,
  )
  if (!success) console.error(error)
  closePopup()
  goToListView()
}

const { formatDate } = useDateFormat()
</script>
<style scoped></style>
