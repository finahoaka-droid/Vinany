<template>
  <div class="card bg-base-100">
    <div class="card-body">
      <div v-if="donneesFacebookBrute">
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label for="donneesFacebookBruteId" class="block text-sm font-medium mb-1">Id</label>
            <div id="donneesFacebookBruteId" class="input w-full bg-base-100 cursor-default">
              <span>{{
                donneesFacebookBrute.id ? $n(donneesFacebookBrute.id, 'decimal') : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteLongueurMessage" class="block text-sm font-medium mb-1"
              >Longueur message</label
            >
            <div
              id="donneesFacebookBruteLongueurMessage"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookBrute.longueurMessage
                  ? $n(donneesFacebookBrute.longueurMessage, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteNbHashtags" class="block text-sm font-medium mb-1"
              >Nb hashtags</label
            >
            <div
              id="donneesFacebookBruteNbHashtags"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookBrute.nbHashtags
                  ? $n(donneesFacebookBrute.nbHashtags, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteNbTags" class="block text-sm font-medium mb-1"
              >Nb tags</label
            >
            <div id="donneesFacebookBruteNbTags" class="input w-full bg-base-100 cursor-default">
              <span>{{
                donneesFacebookBrute.nbTags ? $n(donneesFacebookBrute.nbTags, 'decimal') : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label
              for="donneesFacebookBruteContientLienExterne"
              class="block text-sm font-medium mb-1"
              >Contient lien externe</label
            >
            <div
              id="donneesFacebookBruteContientLienExterne"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{ donneesFacebookBrute.contientLienExterne ?? '' }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteContientEmoji" class="block text-sm font-medium mb-1"
              >Contient emoji</label
            >
            <div
              id="donneesFacebookBruteContientEmoji"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{ donneesFacebookBrute.contientEmoji ?? '' }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteContientQuestion" class="block text-sm font-medium mb-1"
              >Contient question</label
            >
            <div
              id="donneesFacebookBruteContientQuestion"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{ donneesFacebookBrute.contientQuestion ?? '' }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteTypePost" class="block text-sm font-medium mb-1"
              >Type post</label
            >
            <div id="donneesFacebookBruteTypePost" class="input w-full bg-base-100 cursor-default">
              <span>{{ donneesFacebookBrute.typePost ?? '' }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteRatioImage" class="block text-sm font-medium mb-1"
              >Ratio image</label
            >
            <div
              id="donneesFacebookBruteRatioImage"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{ donneesFacebookBrute.ratioImage ?? '' }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteNbPhotosAlbum" class="block text-sm font-medium mb-1"
              >Nb photos album</label
            >
            <div
              id="donneesFacebookBruteNbPhotosAlbum"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookBrute.nbPhotosAlbum
                  ? $n(donneesFacebookBrute.nbPhotosAlbum, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteDureeVideo" class="block text-sm font-medium mb-1"
              >Duree video</label
            >
            <div
              id="donneesFacebookBruteDureeVideo"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookBrute.dureeVideo
                  ? $n(donneesFacebookBrute.dureeVideo, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label
              for="donneesFacebookBruteLongueurTitreVideo"
              class="block text-sm font-medium mb-1"
              >Longueur titre video</label
            >
            <div
              id="donneesFacebookBruteLongueurTitreVideo"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookBrute.longueurTitreVideo
                  ? $n(donneesFacebookBrute.longueurTitreVideo, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteJourSemaine" class="block text-sm font-medium mb-1"
              >Jour semaine</label
            >
            <div
              id="donneesFacebookBruteJourSemaine"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{ donneesFacebookBrute.jourSemaine ?? '' }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteHeurePublication" class="block text-sm font-medium mb-1"
              >Heure publication</label
            >
            <div
              id="donneesFacebookBruteHeurePublication"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookBrute.heurePublication
                  ? $n(donneesFacebookBrute.heurePublication, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label
              for="donneesFacebookBruteJoursDepuisDernierPost"
              class="block text-sm font-medium mb-1"
              >Jours depuis dernier post</label
            >
            <div
              id="donneesFacebookBruteJoursDepuisDernierPost"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookBrute.joursDepuisDernierPost
                  ? $n(donneesFacebookBrute.joursDepuisDernierPost, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteNbPosts7j" class="block text-sm font-medium mb-1"
              >Nb posts7j</label
            >
            <div id="donneesFacebookBruteNbPosts7j" class="input w-full bg-base-100 cursor-default">
              <span>{{
                donneesFacebookBrute.nbPosts7j
                  ? $n(donneesFacebookBrute.nbPosts7j, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteNbPosts30j" class="block text-sm font-medium mb-1"
              >Nb posts30j</label
            >
            <div
              id="donneesFacebookBruteNbPosts30j"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookBrute.nbPosts30j
                  ? $n(donneesFacebookBrute.nbPosts30j, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteVues" class="block text-sm font-medium mb-1"
              >Vues</label
            >
            <div id="donneesFacebookBruteVues" class="input w-full bg-base-100 cursor-default">
              <span>{{
                donneesFacebookBrute.vues ? $n(donneesFacebookBrute.vues, 'decimal') : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteReactions" class="block text-sm font-medium mb-1"
              >Reactions</label
            >
            <div id="donneesFacebookBruteReactions" class="input w-full bg-base-100 cursor-default">
              <span>{{
                donneesFacebookBrute.reactions
                  ? $n(donneesFacebookBrute.reactions, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteCommentaires" class="block text-sm font-medium mb-1"
              >Commentaires</label
            >
            <div
              id="donneesFacebookBruteCommentaires"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookBrute.commentaires
                  ? $n(donneesFacebookBrute.commentaires, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div class="md:col-span-2">
            <label for="donneesFacebookBruteMessage" class="block text-sm font-medium mb-1"
              >Texte</label
            >
            <div
              id="donneesFacebookBruteMessage"
              class="textarea w-full bg-base-100 cursor-default whitespace-pre-wrap h-auto"
            >
              <span>{{ donneesFacebookBrute.message ?? '--' }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteReel" class="block text-sm font-medium mb-1"
              >Reel</label
            >
            <div id="donneesFacebookBruteReel" class="input w-full bg-base-100 cursor-default">
              <span>{{ donneesFacebookBrute.reel ?? '--' }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteVuesSponsorisees" class="block text-sm font-medium mb-1"
              >Vues sponsorisées</label
            >
            <div
              id="donneesFacebookBruteVuesSponsorisees"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookBrute.vuesSponsorisees != null
                  ? $n(donneesFacebookBrute.vuesSponsorisees, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookBruteDateInsertion" class="block text-sm font-medium mb-1"
              >Date insertion</label
            >
            <div
              id="donneesFacebookBruteDateInsertion"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{ donneesFacebookBrute.dateInsertion ?? '' }}</span>
            </div>
          </div>
        </div>
        <div class="flex justify-end gap-3 mt-6">
          <GenesisButton
            @click="goToUpdateFormView(donneesFacebookBrute)"
            class="btn btn-outline btn-neutral"
          >
            <EditIcon class="mr-2" />
            <span>{{ $t('button.update') }}</span>
          </GenesisButton>
          <GenesisButton
            @click="openDeletePopup(donneesFacebookBrute)"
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
    :message="`Êtes-vous sûr de vouloir supprimer DonneesFacebookBrute donneesFacebookBrute?.id ?`"
    subMessage="Cette action est irréversible."
    @confirm="confirmDelete"
    @cancel="closePopup"
  />
</template>

<script setup lang="ts">
import type { PropType } from 'vue'

import type { DonneesFacebookBrute } from '@/models/DonneesFacebookBruteModel'
import GenesisButton from '@/components/button/GenesisButton.vue'
import { usePopup } from '@/composables/usePopup'
import { useDonneesFacebookBrutes } from '@/composables/useDonneesFacebookBrutes'
import DeleteConfirmationPopup from '@/components/popup/DeleteConfirmationPopup.vue'
import TrashIcon from '@/components/icons/TrashIcon.vue'
import EditIcon from '@/components/icons/EditIcon.vue'
import { useDateFormat } from '@/composables/useDateFormat'

const props = defineProps({
  donneesFacebookBrute: {
    type: Object as PropType<DonneesFacebookBrute>,
    required: true,
  },
})
// Stores
const { closePopup, openPopup, visible: deletePopup } = usePopup(false)
const { deleteDonneesFacebookBrute, goToListView, goToUpdateFormView } = useDonneesFacebookBrutes()

// Methods
const openDeletePopup = (entity: DonneesFacebookBrute) => {
  if (!entity) return
  openPopup()
}

const confirmDelete = async () => {
  const { success, error } = await deleteDonneesFacebookBrute(props.donneesFacebookBrute)
  if (!success) console.error(error)
  closePopup()
  goToListView()
}

const { formatDate } = useDateFormat()
</script>
<style scoped></style>
