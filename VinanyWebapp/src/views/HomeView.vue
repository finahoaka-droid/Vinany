<template>
  <div>
    <!-- ============================== EN-TÊTE ============================== -->
    <PageHero
      pill="Prototype · Akademia Fanamby"
      title="Vos publications"
      highlight="entrent en jeu."
      subtitle="De la collecte Facebook à la prédiction d'impact, Vinany aide à décider de chaque publication grâce à des modèles entraînés sur votre propre page."
    >
      <div class="flex gap-3">
        <router-link to="/collecte" class="btn btn-primary btn-lg">
          Lancer une collecte <font-awesome-icon icon="arrow-up-right" />
        </router-link>
        <router-link to="/simulation" class="btn btn-outline btn-lg">
          Simuler un post <font-awesome-icon icon="fas fa-play" class="text-xs" />
        </router-link>
      </div>

      <template #aside>
        <!-- Les 4 étapes, cartes décalées -->
        <ol class="grid gap-4">
          <li v-for="(step, i) in modules" :key="step.to" :class="i % 2 === 1 ? 'ml-12' : 'mr-12'">
            <router-link
              :to="step.to"
              class="step-card cut-tr flex items-center gap-4 rounded-2xl p-5 [--cut:20px]"
            >
              <span
                class="grid h-12 w-12 shrink-0 place-items-center rounded-xl text-lg"
                :class="step.chip"
              >
                <font-awesome-icon :icon="step.icon" />
              </span>
              <span class="min-w-0">
                <span class="pretitle block text-white/70">{{ step.num }}</span>
                <span class="block truncate text-h4 text-white">{{ step.title }}</span>
              </span>
            </router-link>
          </li>
        </ol>
      </template>
    </PageHero>

    <!-- ============================== FEUILLE ============================== -->
    <section class="page-sheet">
      <div class="mx-auto max-w-7xl space-y-24 px-10 pb-24 pt-20">
        <!-- Modules -->
        <div>
          <h2 class="text-[60px] font-bold leading-[1.05] tracking-tight">
            De la donnée<br /><span class="text-violet">à la décision.</span>
          </h2>
          <p class="mt-5 max-w-md text-body-lg text-navy-60">
            Quatre étapes, de la donnée brute à la décision de publication.
          </p>
          <ul class="mt-14 grid grid-cols-4 gap-6 [grid-auto-rows:1fr]">
            <FeatureCard
              v-for="m in modules"
              :key="m.to"
              :icon="m.icon"
              :title="m.title"
              :text="m.text"
              :items="m.items"
              :to="m.to"
              :cta="m.cta"
            />
          </ul>
        </div>

        <!-- Bloc sombre : la décision par la donnée -->
        <div class="navy-block grid grid-cols-2 items-center gap-14 p-16">
          <div>
            <h2 class="text-[48px] font-bold leading-[1.05] tracking-tight">
              Vinany, c'est<br /><span class="text-green">la décision par la donnée.</span>
            </h2>
            <div class="mt-10 grid gap-4">
              <router-link v-for="l in decisionLinks" :key="l.to" :to="l.to" class="mint-link">
                <span>{{ l.label }}</span>
                <font-awesome-icon icon="arrow-down-right" />
              </router-link>
            </div>
          </div>
          <div class="grid gap-5">
            <div class="stat-gradient p-9">
              <p class="stat-gradient__value">{{ nbPublications }}</p>
              <p class="mt-4 text-h5">Publications collectées</p>
              <p class="text-small text-navy-80">{{ pageLabel }}</p>
            </div>
            <div class="stat-gradient p-9">
              <p class="stat-gradient__value">{{ modelesFiables }}</p>
              <p class="mt-4 text-h5">Modèles fiables</p>
              <p class="text-small text-navy-80">
                Modèles qui battent la référence au dernier entraînement
              </p>
            </div>
          </div>
        </div>

        <!-- Données -->
        <div>
          <h2 class="text-[48px] font-bold leading-[1.05] tracking-tight">
            Vos données, <span class="text-violet">en un clic.</span>
          </h2>
          <div class="mt-10 grid grid-cols-3 gap-6">
            <div v-for="e in entities" :key="e.title" class="ice-card p-9">
              <span
                class="grid h-12 w-12 place-items-center rounded-md bg-violet text-lg text-white"
              >
                <font-awesome-icon :icon="e.icon" />
              </span>
              <h3 class="mt-10 text-h4">{{ e.title }}</h3>
              <p class="mt-1 text-small opacity-80">{{ e.subtitle }}</p>
              <button class="btn btn-secondary btn-sm mt-5" @click="e.list()">
                Voir la liste <font-awesome-icon icon="arrow-up-right" />
              </button>
            </div>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import { computed, onMounted, ref } from 'vue'
import FeatureCard from '@/components/common/FeatureCard.vue'
import PageHero from '@/components/layout/PageHero.vue'
import { getAll as getAllBrutes } from '@/services/DonneesFacebookBruteService'
import { PaginationRequestParameter } from '@/models/api/RequestModel'
import EntrainementService from '@/services/EntrainementService'
import CollecteService from '@/services/CollecteService'
import { useDonneesFacebookBrutes } from '@/composables/useDonneesFacebookBrutes'
import { useDonneesFacebookEncodeds } from '@/composables/useDonneesFacebookEncodeds'
import { useModelesClassificationFacebooks } from '@/composables/useModelesClassificationFacebooks'

const { t } = useI18n()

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
      'Test final sur les derniers mois',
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
    title: 'Prédiction',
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
    title: 'Recommandation',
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
    subtitle: 'Valeurs telles que collectées',
    icon: 'fas fa-database',
    list: () => brutes.goToListView(),
    create: () => brutes.goToCreateFormView(),
  },
  {
    title: 'Données encodées',
    subtitle: 'Prêtes pour Weka, avec leurs classes',
    icon: 'fas fa-table-cells',
    list: () => encodeds.goToListView(),
    create: () => encodeds.goToCreateFormView(),
  },
  {
    title: 'Modèles',
    subtitle: 'Algorithme, cible et exactitude',
    icon: 'fas fa-diagram-project',
    list: () => modeles.goToListView(),
    create: () => modeles.goToCreateFormView(),
  },
]

const decisionLinks = [
  { to: '/simulation', label: "Prédire l'engagement" },
  { to: '/recommandation', label: 'Recommander les profils gagnants' },
  { to: '/recommandation', label: 'Suggérer des améliorations' },
]

/* Chiffres clés : lus dans la base et le dernier entraînement (« — » si indisponible) */
const totalPublications = ref<number | null>(null)
const nomPage = ref<string | null>(null)
const fiables = ref<{ ok: number; total: number } | null>(null)

const nbPublications = computed(() =>
  totalPublications.value === null ? '—' : totalPublications.value.toLocaleString('fr-FR'),
)
const pageLabel = computed(() =>
  nomPage.value ? `Page ${nomPage.value}` : 'Table des données brutes',
)
const modelesFiables = computed(() =>
  fiables.value ? `${fiables.value.ok} / ${fiables.value.total}` : '—',
)

onMounted(async () => {
  try {
    const res = await getAllBrutes(new PaginationRequestParameter(0, 1))
    totalPublications.value = res.pagination?.totalElements ?? null
  } catch {
    totalPublications.value = null
  }
  try {
    const conf = await CollecteService.getConfiguration()
    nomPage.value = conf?.nomPage ?? null
  } catch {
    nomPage.value = null
  }
  const dernier = await EntrainementService.getDernierResultat()
  if (dernier?.cibles?.length) {
    fiables.value = {
      ok: dernier.cibles.filter((c) => c.verdict === 'FIABLE').length,
      total: dernier.cibles.length,
    }
  }
})
</script>
