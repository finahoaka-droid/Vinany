<template>
  <!-- Top profils observés maximisant les classes voulues -->
  <div class="space-y-4">
    <AlertBanner
      v-if="!profilsRecommandes || profilsRecommandes.length === 0"
      type="info"
      :message="$t('recommandation.profils.aucun')"
    />

    <SectionCard
      v-for="p in profilsRecommandes"
      :key="p.rang"
      :title="$t('recommandation.profils.rang', { rang: p.rang })"
      :icon="p.rang === 1 ? 'fas fa-trophy' : 'fas fa-medal'"
      :tone="p.rang === 1 ? 'success' : p.rang === 2 ? 'primary' : 'secondary'"
    >
      <!-- Score conjoint -->
      <div class="flex items-center gap-3 mb-4">
        <span class="text-sm text-base-content/70">{{ $t('recommandation.profils.score') }} :</span>
        <span class="badge badge-lg font-bold" :class="scoreBadge(p.scoreConjoint)">
          {{ p.scoreConjoint }} %
        </span>
      </div>

      <!-- Caractéristiques du profil -->
      <div class="grid grid-cols-2 sm:grid-cols-3 gap-2 text-sm mb-4">
        <div v-for="[key, val] in profilItems(p.profil)" :key="key" class="flex flex-col">
          <span class="text-xs text-base-content/75">{{ labelFeature(key) }}</span>
          <span class="font-medium">{{ formatVal(key, val) }}</span>
        </div>
      </div>

      <!-- Probabilités par cible -->
      <div v-if="p.confidences && Object.keys(p.confidences).length > 0" class="mt-3">
        <p class="text-xs text-base-content/75 mb-2">
          {{ $t('recommandation.profils.confidences') }}
        </p>
        <div class="flex flex-wrap gap-2">
          <div
            v-for="(proba, cible) in p.confidences"
            :key="cible"
            class="badge badge-outline badge-sm"
          >
            {{ cibleLabel(String(cible)) }} : {{ proba }} %
          </div>
        </div>
      </div>
    </SectionCard>
  </div>
</template>

<script setup lang="ts">
import SectionCard from '@/components/common/SectionCard.vue'
import AlertBanner from '@/components/common/AlertBanner.vue'
import type { ProfilRecommande } from '@/models/RecommandationModel'

defineProps<{ profilsRecommandes: ProfilRecommande[] | null }>()

const LABELS: Record<string, string> = {
  type_post: 'Type de post',
  jour_semaine: 'Jour',
  heure_publication: 'Heure',
  longueur_message: 'Longueur message',
  nb_hashtags: 'Hashtags',
  nb_tags: 'Tags',
  contient_lien_externe: 'Lien externe',
  contient_emoji: 'Emoji',
  contient_question: 'Question',
  ratio_image: 'Ratio image',
  nb_photos_album: 'Photos album',
  duree_video: 'Durée vidéo (s)',
  longueur_titre_video: 'Titre vidéo',
  jours_depuis_dernier_post: 'Jours depuis dernier post',
  nb_posts_7j: 'Posts 7 jours',
  nb_posts_30j: 'Posts 30 jours',
  reel: 'Reel',
  sponsorisee: 'Sponsorisée',
  nb_emojis: "Nombre d'emojis",
  nb_sauts_ligne: 'Retours à la ligne',
  nb_exclamations: "Points d'exclamation",
  part_majuscules: 'Majuscules',
  nb_chiffres: 'Chiffres',
}

function labelFeature(key: string) {
  return LABELS[key] ?? key
}

function profilItems(profil: Record<string, string>) {
  return Object.entries(profil).filter(([, v]) => v !== '')
}

function formatVal(key: string, val: string) {
  if (key === 'part_majuscules') return `${Math.round(Number(val) * 100)} %`
  if (key.startsWith('nb_')) return String(Math.round(Number(val)))
  if (key.startsWith('contient_') || key === 'reel' || key === 'sponsorisee') {
    return val === 'true' ? 'Oui' : 'Non'
  }
  if (key === 'heure_publication') return `${val}h`
  if (key === 'duree_video') return `${val} s`
  return val || '—'
}

function cibleLabel(cible: string) {
  if (cible === 'reactions_classe') return 'Réactions'
  if (cible === 'commentaires_classe') return 'Commentaires'
  if (cible === 'vues_classe') return 'Vues'
  return cible
}

function scoreBadge(score: number) {
  if (score >= 60) return 'badge-success'
  if (score >= 30) return 'badge-warning'
  return 'badge-error'
}
</script>
