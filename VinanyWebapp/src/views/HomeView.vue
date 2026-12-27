<template>
  <div class="space-y-16 md:space-y-24">
    <AlertBanner
      v-if="session.serveurInjoignable"
      type="error"
      :message="$t('compte.erreurs.serveur')"
    />
    <AlertBanner
      v-else-if="!pages.active"
      type="info"
      :title="$t('compte.sansPage.titre')"
      :message="$t('compte.sansPage.texte')"
    >
      <template #actions>
        <router-link to="/collecte" class="btn btn-outline btn-sm">{{
          $t('collecte.start')
        }}</router-link>
        <router-link to="/pages" class="btn btn-primary btn-sm">{{
          $t('pages.ajouter')
        }}</router-link>
      </template>
    </AlertBanner>
    <AlertBanner
      v-else-if="!pages.active.nbPublications"
      type="info"
      :title="pages.libelle(pages.active)"
      :message="$t('pages.sansPublication')"
    />

    <section
      class="on-navy bg-hero relative isolate overflow-hidden rounded-3xl px-6 py-10 text-white sm:px-10 sm:py-16 lg:rounded-2xl lg:px-16 lg:py-20"
    >
      <div class="grid items-center gap-12 lg:grid-cols-12">
        <div class="min-w-0 lg:col-span-7">
          <span class="glass-dark pretitle inline-flex items-center gap-2 rounded-full px-3 py-2">
            <span class="h-2 w-2 rounded-full bg-green"></span>
            {{ $t('home.simple_welcome') }} · {{ $t('projectName') }}
          </span>

          <h1 class="mt-6 text-h1">
            Vos publications<br />
            <span class="text-gradient-green">entrent en jeu.</span>
          </h1>

          <p class="mt-6 max-w-xl text-body-lg text-white/75">
            De la collecte Facebook à la prédiction d'impact, Vinany accompagne chaque décision de
            publication avec des modèles entraînés sur vos propres données.
          </p>

          <div class="mt-8 flex flex-col gap-3 xs:flex-row">
            <router-link to="/collecte" class="btn btn-primary btn-lg">
              Lancer une collecte <font-awesome-icon icon="arrow-up-right" />
            </router-link>
            <router-link to="/simulation" class="btn btn-outline btn-lg">
              Simuler un post <font-awesome-icon icon="fas fa-play" class="text-xs" />
            </router-link>
          </div>
        </div>

        <!-- Pipeline en cartes de verre -->
        <div class="min-w-0 lg:col-span-5">
          <ol class="relative grid grid-cols-1 gap-3 xs:grid-cols-2 lg:grid-cols-1">
            <li
              v-for="(step, i) in modules"
              :key="step.to"
              class="glass-dark cut-tr flex items-center gap-4 rounded-2xl p-4 [--cut:16px]"
              :class="i % 2 === 1 ? 'lg:ml-10' : ''"
            >
              <span
                class="grid h-11 w-11 shrink-0 place-items-center rounded-xl text-lg"
                :class="step.chip"
              >
                <font-awesome-icon :icon="step.icon" />
              </span>
              <div class="min-w-0">
                <p class="pretitle text-white/50">{{ step.num }}</p>
                <p class="truncate text-h5">{{ step.short }}</p>
              </div>
            </li>
          </ol>
        </div>
      </div>
    </section>

    <!-- ============================ MODULES ============================ -->
    <section>
      <div class="mb-8 flex flex-col justify-between gap-4 md:flex-row md:items-end">
        <div>
          <!-- <p class="pretitle text-primary">{{ $t('home.titles.views') }}</p> -->
          <h2 class="mt-2 text-h2">
            Un pipeline complet,<br class="hidden sm:block" />
            de la donnée à la décision.
          </h2>
        </div>
        <!-- <p class="max-w-md text-body text-navy-60">
          Quatre étapes enchaînées : chaque module alimente le suivant pour des recommandations
          toujours plus justes.
        </p> -->
      </div>

      <ul class="grid gap-6 sm:grid-cols-2 sm:[grid-auto-rows:1fr] xl:grid-cols-4">
        <FeatureCard
          v-for="m in modules"
          :key="m.to"
          :icon="m.icon"
          :title="m.title"
          :text="m.text"
          :to="m.to"
          :cta="m.cta"
        />
      </ul>
    </section>

    <!-- ============================ DONNÉES ============================ -->
    <section>
      <div class="mb-8">
        <!-- <p class="pretitle text-primary">{{ $t('home.titles.entities') }}</p> -->
        <h2 class="mt-2 text-h2">Vos données, en un clic.</h2>
      </div>

      <div class="grid gap-4 md:grid-cols-3">
        <div
          v-for="e in entities"
          :key="e.title"
          class="card border border-base-300 bg-base-100 transition-colors hover:border-primary/40"
        >
          <div class="card-body gap-4 p-6">
            <div class="flex items-center gap-3">
              <span class="grid h-11 w-11 place-items-center rounded-xl bg-primary/10 text-primary">
                <font-awesome-icon :icon="e.icon" />
              </span>
              <div>
                <h3 class="text-h5">{{ e.title }}</h3>
                <p class="text-small text-navy-60">{{ e.subtitle }}</p>
              </div>
            </div>
            <div class="mt-auto flex flex-wrap gap-2">
              <button class="btn btn-primary btn-sm flex-1" @click="e.list()">Voir la liste</button>
              <!-- <button class="btn btn-outline btn-sm flex-1" @click="e.create()">
                <font-awesome-icon icon="fas fa-plus" class="text-xs" /> Ajouter
              </button> -->
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ============================== CTA ============================== -->
    <section
      class="flex flex-col items-start justify-between gap-6 rounded-3xl bg-navy px-6 py-8 text-white sm:flex-row sm:items-center sm:px-10 sm:py-10"
    >
      <h2 class="text-h2">Passez à l'analyse data.</h2>
      <router-link to="/recommandation" class="btn btn-primary btn-lg">
        Voir les recommandations <font-awesome-icon icon="arrow-up-right" />
      </router-link>
    </section>
  </div>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import AlertBanner from '@/components/common/AlertBanner.vue'
import FeatureCard from '@/components/common/FeatureCard.vue'
import { useDonneesFacebookBrutes } from '@/composables/useDonneesFacebookBrutes'
import { useDonneesFacebookEncodeds } from '@/composables/useDonneesFacebookEncodeds'
import { useModelesClassificationFacebooks } from '@/composables/useModelesClassificationFacebooks'
import { useSessionStore } from '@/stores/useSessionStore'
import { usePagesStore } from '@/stores/usePagesStore'

const { t } = useI18n()
const session = useSessionStore()
const pages = usePagesStore()

const brutes = useDonneesFacebookBrutes()
const encodeds = useDonneesFacebookEncodeds()
const modeles = useModelesClassificationFacebooks()

const modules = [
  {
    num: '01',
    to: '/collecte',
    icon: 'fas fa-cloud-arrow-down',
    chip: 'bg-green text-navy',
    short: t('navbar.short.collecte'),
    title: 'Collecte Facebook',
    text: 'Publications Facebook par période, métriques calculées en direct',
    items: [
      'Période libre ou préréglée : 30 jours, 90 jours, 12 mois',
      'Progression en direct, étape par étape',
      'Enrichissement NLP, encodage et export CSV',
    ],
    cta: 'Lancer une collecte',
  },
  {
    num: '02',
    to: '/entrainement',
    icon: 'fas fa-brain',
    chip: 'bg-violet text-white',
    short: t('navbar.short.entrainement'),
    title: 'Entraînement Weka',
    text: 'Modèles de classification entraînés sur vos propres posts',
    items: [
      'Deux algorithmes : J48 et Random Forest',
      'Évaluation par validation croisée',
      'Modèles stockés en base, prêts à prédire',
    ],
    cta: "Lancer l'entraînement",
  },
  {
    num: '03',
    to: '/simulation',
    icon: 'fas fa-wand-magic-sparkles',
    chip: 'bg-white text-navy',
    short: t('navbar.short.simulation'),
    title: 'Simulation & Prédiction',
    text: "L'impact d'un post estimé avant de le publier",
    items: [
      'Texte, média et créneau de publication',
      'Exemples rapides : photo, vidéo, album, lien',
      'Classe estimée et probabilités associées',
    ],
    cta: "Prédire l'impact",
  },
  {
    num: '04',
    to: '/recommandation',
    icon: 'fas fa-lightbulb',
    chip: 'bg-violet-20 text-navy',
    short: t('navbar.short.recommandation'),
    title: 'Recommandations',
    text: 'Profils optimaux et pistes pour améliorer un brouillon',
    items: [
      'Mode RECOMMANDER : profils optimaux',
      'Mode SUGGERER : amélioration de brouillon',
      'Cibles : réactions, commentaires, vues',
    ],
    cta: 'Voir les suggestions',
  },
]

const entities = [
  {
    title: 'Données brutes',
    subtitle: 'DonneesFacebookBrute',
    icon: 'fas fa-database',
    list: () => brutes.goToListView(),
    create: () => brutes.goToCreateFormView(),
  },
  {
    title: 'Données encodées',
    subtitle: 'DonneesFacebookEncoded',
    icon: 'fas fa-table-cells',
    list: () => encodeds.goToListView(),
    create: () => encodeds.goToCreateFormView(),
  },
  {
    title: 'Modèles de classification',
    subtitle: 'ModelesClassificationFacebook',
    icon: 'fas fa-diagram-project',
    list: () => modeles.goToListView(),
  },
]
</script>
