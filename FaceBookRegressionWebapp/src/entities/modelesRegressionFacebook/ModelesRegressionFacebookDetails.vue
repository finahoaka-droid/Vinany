<template>
  <div class="card bg-base-100">
    <div class="card-body">
      <div v-if="modelesRegressionFacebook">
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label for="modelesRegressionFacebookId" class="block text-sm font-medium mb-1"
              >Id</label
            >
            <div id="modelesRegressionFacebookId" class="input w-full bg-base-100 cursor-default">
              <span>{{
                modelesRegressionFacebook.id ? $n(modelesRegressionFacebook.id, 'decimal') : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="modelesRegressionFacebookNomModele" class="block text-sm font-medium mb-1"
              >Nom modele</label
            >
            <div
              id="modelesRegressionFacebookNomModele"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{ modelesRegressionFacebook.nomModele ?? '' }}</span>
            </div>
          </div>
          <div>
            <label for="modelesRegressionFacebookTypeModele" class="block text-sm font-medium mb-1"
              >Type modele</label
            >
            <div
              id="modelesRegressionFacebookTypeModele"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{ modelesRegressionFacebook.typeModele ?? '' }}</span>
            </div>
          </div>
          <div>
            <label
              for="modelesRegressionFacebookVariableCible"
              class="block text-sm font-medium mb-1"
              >Variable cible</label
            >
            <div
              id="modelesRegressionFacebookVariableCible"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{ modelesRegressionFacebook.variableCible ?? '' }}</span>
            </div>
          </div>
          <div>
            <label for="modelesRegressionFacebookMse" class="block text-sm font-medium mb-1"
              >Mse</label
            >
            <div id="modelesRegressionFacebookMse" class="input w-full bg-base-100 cursor-default">
              <span>{{
                modelesRegressionFacebook.mse ? $n(modelesRegressionFacebook.mse, 'decimal') : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="modelesRegressionFacebookR2" class="block text-sm font-medium mb-1"
              >R2</label
            >
            <div id="modelesRegressionFacebookR2" class="input w-full bg-base-100 cursor-default">
              <span>{{
                modelesRegressionFacebook.r2 ? $n(modelesRegressionFacebook.r2, 'decimal') : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label
              for="modelesRegressionFacebookDateEntrainement"
              class="block text-sm font-medium mb-1"
              >Date entrainement</label
            >
            <div
              id="modelesRegressionFacebookDateEntrainement"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{ modelesRegressionFacebook.dateEntrainement ?? '' }}</span>
            </div>
          </div>
          <div>
            <label
              for="modelesRegressionFacebookModeleBinaire"
              class="block text-sm font-medium mb-1"
              >Modele binaire</label
            >
            <div
              id="modelesRegressionFacebookModeleBinaire"
              class="input w-full bg-base-100 cursor-default"
            >
              <img
                :src="getUrl(modelesRegressionFacebook.modeleBinaire)"
                alt="Modele binaire"
                class="max-h-full max-w-full"
              />
            </div>
          </div>
        </div>
        <div class="flex justify-end gap-3 mt-6">
          <GenesisButton
            @click="goToUpdateFormView(modelesRegressionFacebook)"
            class="btn btn-outline btn-neutral"
          >
            <EditIcon class="mr-2" />
            <span>{{ $t('button.update') }}</span>
          </GenesisButton>
          <GenesisButton
            @click="openDeletePopup(modelesRegressionFacebook)"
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
    :message="`Êtes-vous sûr de vouloir supprimer ModelesRegressionFacebook modelesRegressionFacebook?.id ?`"
    subMessage="Cette action est irréversible."
    @confirm="confirmDelete"
    @cancel="closePopup"
  />
</template>

<script setup lang="ts">
import type { PropType } from 'vue'
import { getUrl } from '@/composables/useImage'
import type { ModelesRegressionFacebook } from '@/models/ModelesRegressionFacebookModel'
import GenesisButton from '@/components/button/GenesisButton.vue'
import { usePopup } from '@/composables/usePopup'
import { useModelesRegressionFacebooks } from '@/composables/useModelesRegressionFacebooks'
import DeleteConfirmationPopup from '@/components/popup/DeleteConfirmationPopup.vue'
import TrashIcon from '@/components/icons/TrashIcon.vue'
import EditIcon from '@/components/icons/EditIcon.vue'
import { useDateFormat } from '@/composables/useDateFormat'

const props = defineProps({
  modelesRegressionFacebook: {
    type: Object as PropType<ModelesRegressionFacebook>,
    required: true,
  },
})
// Stores
const { closePopup, openPopup, visible: deletePopup } = usePopup(false)
const { deleteModelesRegressionFacebook, goToListView, goToUpdateFormView } =
  useModelesRegressionFacebooks()

// Methods
const openDeletePopup = (entity: ModelesRegressionFacebook) => {
  if (!entity) return
  openPopup()
}

const confirmDelete = async () => {
  const { success, error } = await deleteModelesRegressionFacebook(props.modelesRegressionFacebook)
  if (!success) console.error(error)
  closePopup()
  goToListView()
}

const { formatDate } = useDateFormat()
</script>
<style scoped></style>
