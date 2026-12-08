<template>
  <div class="w-full">
    <!-- Header -->
    <div class="mb-6 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
      <h3 class="text-2xl font-bold tracking-tight text-base-content sm:text-3xl">
        DonneesFacebookBrute /
        <span class="text-base-content/50 font-normal">{{ $t('entity.update.nav') }}</span>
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

    <!-- Form -->
    <div v-if="entity">
      <donneesFacebookBrute-form
        :donneesFacebookBrute="entity"
        :violations="violations"
        :submit-label="$t('entity.update.submitLabel', { entity: 'DonneesFacebookBrute' })"
        @submit="updateHandler"
        @cancel="cancelHandler"
      />
    </div>

    <!-- Alert -->
    <AlertPopup
      :message="message ?? undefined"
      title="Error 500"
      :visible="alertPopup"
      @close="closePopup"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import DonneesFacebookBruteForm from '@/entities/donneesFacebookBrute/DonneesFacebookBruteForm.vue'
import AlertPopup from '@/components/popup/AlertPopup.vue'
import { useDonneesFacebookBrutes } from '@/composables/useDonneesFacebookBrutes'
import {
  DonneesFacebookBrute,
  DonneesFacebookBruteFormDTO,
} from '@/models/DonneesFacebookBruteModel'
import { usePopup } from '@/composables/usePopup'
import GenesisButton from '@/components/button/GenesisButton.vue'
import LeftArrowIcon from '@/components/icons/LeftArrowIcon.vue'
import { useFreezeScreenStore } from '@/stores/useFreezeScreenStore.ts'

const route = useRoute()
const pathId = Number(route.params.id)
const { closePopup, openPopup, visible: alertPopup } = usePopup()
const {
  getDonneesFacebookBruteById,
  goToListView,
  updateDonneesFacebookBrute,
  viewDonneesFacebookBrute,
  message,
} = useDonneesFacebookBrutes()
const entity = ref<DonneesFacebookBrute | null>(null)
const freezeStore = useFreezeScreenStore()

const violations = ref<Record<string, string> | null>(null)

const updateHandler = async (formDTO: Partial<DonneesFacebookBruteFormDTO>) => {
  freezeStore.freeze('Updating donneesFacebookBrute ' + pathId + ' ...')
  try {
    const data = await updateDonneesFacebookBrute(pathId, formDTO)
    if (data && !message.value) viewDonneesFacebookBrute(data)
    else throw new Error(String(message.value))
  } catch (error: unknown) {
    console.error(error)
  } finally {
    freezeStore.unfreeze()
  }
}

const cancelHandler = () => {
  if (entity.value) {
    viewDonneesFacebookBrute(entity.value)
  }
}

onMounted(async () => {
  const result = await getDonneesFacebookBruteById(pathId)
  if (result.data) {
    entity.value = result.data
  } else {
    openPopup()
  }
})
</script>
<style scoped></style>
