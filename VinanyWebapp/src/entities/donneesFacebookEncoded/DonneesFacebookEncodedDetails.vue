<template>
  <div class="card bg-base-100">
    <div class="card-body">
      <div v-if="donneesFacebookEncoded">
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label for="donneesFacebookEncodedId" class="block text-sm font-medium mb-1">Id</label>
            <div id="donneesFacebookEncodedId" class="input w-full bg-base-100 cursor-default">
              <span>{{
                donneesFacebookEncoded.id ? $n(donneesFacebookEncoded.id, 'decimal') : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label
              for="donneesFacebookEncodedLongueurMessage"
              class="block text-sm font-medium mb-1"
              >Longueur message</label
            >
            <div
              id="donneesFacebookEncodedLongueurMessage"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.longueurMessage
                  ? $n(donneesFacebookEncoded.longueurMessage, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedNbHashtags" class="block text-sm font-medium mb-1"
              >Nb hashtags</label
            >
            <div
              id="donneesFacebookEncodedNbHashtags"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.nbHashtags
                  ? $n(donneesFacebookEncoded.nbHashtags, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedNbTags" class="block text-sm font-medium mb-1"
              >Nb tags</label
            >
            <div id="donneesFacebookEncodedNbTags" class="input w-full bg-base-100 cursor-default">
              <span>{{
                donneesFacebookEncoded.nbTags ? $n(donneesFacebookEncoded.nbTags, 'decimal') : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label
              for="donneesFacebookEncodedContientLienExterne"
              class="block text-sm font-medium mb-1"
              >Contient lien externe</label
            >
            <div
              id="donneesFacebookEncodedContientLienExterne"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.contientLienExterne
                  ? $n(donneesFacebookEncoded.contientLienExterne, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedContientEmoji" class="block text-sm font-medium mb-1"
              >Contient emoji</label
            >
            <div
              id="donneesFacebookEncodedContientEmoji"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.contientEmoji
                  ? $n(donneesFacebookEncoded.contientEmoji, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label
              for="donneesFacebookEncodedContientQuestion"
              class="block text-sm font-medium mb-1"
              >Contient question</label
            >
            <div
              id="donneesFacebookEncodedContientQuestion"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.contientQuestion
                  ? $n(donneesFacebookEncoded.contientQuestion, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedTypePostPhoto" class="block text-sm font-medium mb-1"
              >Type post photo</label
            >
            <div
              id="donneesFacebookEncodedTypePostPhoto"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.typePostPhoto
                  ? $n(donneesFacebookEncoded.typePostPhoto, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedTypePostAlbum" class="block text-sm font-medium mb-1"
              >Type post album</label
            >
            <div
              id="donneesFacebookEncodedTypePostAlbum"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.typePostAlbum
                  ? $n(donneesFacebookEncoded.typePostAlbum, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedTypePostVideo" class="block text-sm font-medium mb-1"
              >Type post video</label
            >
            <div
              id="donneesFacebookEncodedTypePostVideo"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.typePostVideo
                  ? $n(donneesFacebookEncoded.typePostVideo, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedTypePostLien" class="block text-sm font-medium mb-1"
              >Type post lien</label
            >
            <div
              id="donneesFacebookEncodedTypePostLien"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.typePostLien
                  ? $n(donneesFacebookEncoded.typePostLien, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label
              for="donneesFacebookEncodedTypePostEvenement"
              class="block text-sm font-medium mb-1"
              >Type post evenement</label
            >
            <div
              id="donneesFacebookEncodedTypePostEvenement"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.typePostEvenement
                  ? $n(donneesFacebookEncoded.typePostEvenement, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedRatioImage" class="block text-sm font-medium mb-1"
              >Ratio image</label
            >
            <div
              id="donneesFacebookEncodedRatioImage"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.ratioImage
                  ? $n(donneesFacebookEncoded.ratioImage, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedNbPhotosAlbum" class="block text-sm font-medium mb-1"
              >Nb photos album</label
            >
            <div
              id="donneesFacebookEncodedNbPhotosAlbum"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.nbPhotosAlbum
                  ? $n(donneesFacebookEncoded.nbPhotosAlbum, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedDureeVideo" class="block text-sm font-medium mb-1"
              >Duree video</label
            >
            <div
              id="donneesFacebookEncodedDureeVideo"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.dureeVideo
                  ? $n(donneesFacebookEncoded.dureeVideo, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label
              for="donneesFacebookEncodedLongueurTitreVideo"
              class="block text-sm font-medium mb-1"
              >Longueur titre video</label
            >
            <div
              id="donneesFacebookEncodedLongueurTitreVideo"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.longueurTitreVideo
                  ? $n(donneesFacebookEncoded.longueurTitreVideo, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedJourLundi" class="block text-sm font-medium mb-1"
              >Jour lundi</label
            >
            <div
              id="donneesFacebookEncodedJourLundi"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.jourLundi
                  ? $n(donneesFacebookEncoded.jourLundi, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedJourMardi" class="block text-sm font-medium mb-1"
              >Jour mardi</label
            >
            <div
              id="donneesFacebookEncodedJourMardi"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.jourMardi
                  ? $n(donneesFacebookEncoded.jourMardi, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedJourMercredi" class="block text-sm font-medium mb-1"
              >Jour mercredi</label
            >
            <div
              id="donneesFacebookEncodedJourMercredi"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.jourMercredi
                  ? $n(donneesFacebookEncoded.jourMercredi, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedJourJeudi" class="block text-sm font-medium mb-1"
              >Jour jeudi</label
            >
            <div
              id="donneesFacebookEncodedJourJeudi"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.jourJeudi
                  ? $n(donneesFacebookEncoded.jourJeudi, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedJourVendredi" class="block text-sm font-medium mb-1"
              >Jour vendredi</label
            >
            <div
              id="donneesFacebookEncodedJourVendredi"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.jourVendredi
                  ? $n(donneesFacebookEncoded.jourVendredi, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedJourSamedi" class="block text-sm font-medium mb-1"
              >Jour samedi</label
            >
            <div
              id="donneesFacebookEncodedJourSamedi"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.jourSamedi
                  ? $n(donneesFacebookEncoded.jourSamedi, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label
              for="donneesFacebookEncodedHeurePublication"
              class="block text-sm font-medium mb-1"
              >Heure publication</label
            >
            <div
              id="donneesFacebookEncodedHeurePublication"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.heurePublication
                  ? $n(donneesFacebookEncoded.heurePublication, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label
              for="donneesFacebookEncodedJoursDepuisDernierPost"
              class="block text-sm font-medium mb-1"
              >Jours depuis dernier post</label
            >
            <div
              id="donneesFacebookEncodedJoursDepuisDernierPost"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.joursDepuisDernierPost
                  ? $n(donneesFacebookEncoded.joursDepuisDernierPost, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedNbPosts7j" class="block text-sm font-medium mb-1"
              >Nb posts7j</label
            >
            <div
              id="donneesFacebookEncodedNbPosts7j"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.nbPosts7j
                  ? $n(donneesFacebookEncoded.nbPosts7j, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedNbPosts30j" class="block text-sm font-medium mb-1"
              >Nb posts30j</label
            >
            <div
              id="donneesFacebookEncodedNbPosts30j"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.nbPosts30j
                  ? $n(donneesFacebookEncoded.nbPosts30j, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedVues" class="block text-sm font-medium mb-1"
              >Vues</label
            >
            <div id="donneesFacebookEncodedVues" class="input w-full bg-base-100 cursor-default">
              <span>{{
                donneesFacebookEncoded.vues ? $n(donneesFacebookEncoded.vues, 'decimal') : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedReactions" class="block text-sm font-medium mb-1"
              >Reactions</label
            >
            <div
              id="donneesFacebookEncodedReactions"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.reactions
                  ? $n(donneesFacebookEncoded.reactions, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedCommentaires" class="block text-sm font-medium mb-1"
              >Commentaires</label
            >
            <div
              id="donneesFacebookEncodedCommentaires"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.commentaires
                  ? $n(donneesFacebookEncoded.commentaires, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedReel" class="block text-sm font-medium mb-1"
              >Reel</label
            >
            <div id="donneesFacebookEncodedReel" class="input w-full bg-base-100 cursor-default">
              <span>{{
                donneesFacebookEncoded.reel != null
                  ? $n(donneesFacebookEncoded.reel, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedSansTexte" class="block text-sm font-medium mb-1"
              >Sans texte</label
            >
            <div
              id="donneesFacebookEncodedSansTexte"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.sansTexte != null
                  ? $n(donneesFacebookEncoded.sansTexte, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedNbEmojis" class="block text-sm font-medium mb-1"
              >Nb emojis</label
            >
            <div
              id="donneesFacebookEncodedNbEmojis"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.nbEmojis != null
                  ? $n(donneesFacebookEncoded.nbEmojis, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedNbSautsLigne" class="block text-sm font-medium mb-1"
              >Nb retours à la ligne</label
            >
            <div
              id="donneesFacebookEncodedNbSautsLigne"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.nbSautsLigne != null
                  ? $n(donneesFacebookEncoded.nbSautsLigne, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedNbExclamations" class="block text-sm font-medium mb-1"
              >Nb points d'exclamation</label
            >
            <div
              id="donneesFacebookEncodedNbExclamations"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.nbExclamations != null
                  ? $n(donneesFacebookEncoded.nbExclamations, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedPartMajuscules" class="block text-sm font-medium mb-1"
              >Part de majuscules</label
            >
            <div
              id="donneesFacebookEncodedPartMajuscules"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.partMajuscules != null
                  ? $n(donneesFacebookEncoded.partMajuscules, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedNbChiffres" class="block text-sm font-medium mb-1"
              >Nb chiffres</label
            >
            <div
              id="donneesFacebookEncodedNbChiffres"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.nbChiffres != null
                  ? $n(donneesFacebookEncoded.nbChiffres, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedSponsorisee" class="block text-sm font-medium mb-1"
              >Sponsorisée</label
            >
            <div
              id="donneesFacebookEncodedSponsorisee"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{
                donneesFacebookEncoded.sponsorisee != null
                  ? $n(donneesFacebookEncoded.sponsorisee, 'decimal')
                  : '--'
              }}</span>
            </div>
          </div>
          <div>
            <label for="donneesFacebookEncodedDateInsertion" class="block text-sm font-medium mb-1"
              >Date insertion</label
            >
            <div
              id="donneesFacebookEncodedDateInsertion"
              class="input w-full bg-base-100 cursor-default"
            >
              <span>{{ donneesFacebookEncoded.dateInsertion ?? '' }}</span>
            </div>
          </div>
        </div>
        <div class="flex justify-end gap-3 mt-6">
          <GenesisButton
            @click="goToUpdateFormView(donneesFacebookEncoded)"
            class="btn btn-outline btn-neutral"
          >
            <EditIcon class="mr-2" />
            <span>{{ $t('button.update') }}</span>
          </GenesisButton>
          <GenesisButton
            @click="openDeletePopup(donneesFacebookEncoded)"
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
    :message="`Êtes-vous sûr de vouloir supprimer DonneesFacebookEncoded donneesFacebookEncoded?.id ?`"
    subMessage="Cette action est irréversible."
    @confirm="confirmDelete"
    @cancel="closePopup"
  />
</template>

<script setup lang="ts">
import type { PropType } from 'vue'

import type { DonneesFacebookEncoded } from '@/models/DonneesFacebookEncodedModel'
import GenesisButton from '@/components/button/GenesisButton.vue'
import { usePopup } from '@/composables/usePopup'
import { useDonneesFacebookEncodeds } from '@/composables/useDonneesFacebookEncodeds'
import DeleteConfirmationPopup from '@/components/popup/DeleteConfirmationPopup.vue'
import TrashIcon from '@/components/icons/TrashIcon.vue'
import EditIcon from '@/components/icons/EditIcon.vue'
import { useDateFormat } from '@/composables/useDateFormat'

const props = defineProps({
  donneesFacebookEncoded: {
    type: Object as PropType<DonneesFacebookEncoded>,
    required: true,
  },
})
// Stores
const { closePopup, openPopup, visible: deletePopup } = usePopup(false)
const { deleteDonneesFacebookEncoded, goToListView, goToUpdateFormView } =
  useDonneesFacebookEncodeds()

// Methods
const openDeletePopup = (entity: DonneesFacebookEncoded) => {
  if (!entity) return
  openPopup()
}

const confirmDelete = async () => {
  const { success, error } = await deleteDonneesFacebookEncoded(props.donneesFacebookEncoded)
  if (!success) console.error(error)
  closePopup()
  goToListView()
}

const { formatDate } = useDateFormat()
</script>
<style scoped></style>
