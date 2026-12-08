<template>
  <!--
    Planche « Design Systems » reproduite avec les vrais composants du site.
    Sert de référence : si un élément du site diffère de cette page,
    c'est le site qui doit être corrigé.
  -->
  <div class="space-y-16">
    <header>
      <p class="pretitle text-primary">Référence</p>
      <h1 class="mt-2">Design Systems</h1>
      <p class="mt-4 max-w-2xl text-body text-navy-60">
        Cette page reproduit la planche du design system avec les composants réels de Vinany.
      </p>
    </header>

    <div class="grid gap-16 xl:grid-cols-2">
      <!-- ============================ TYPOGRAPHIE ============================ -->
      <section>
        <h2 class="pretitle mb-6">Typography</h2>

        <h3 class="text-h5 mb-4">Headlines</h3>
        <div class="divide-y divide-base-300">
          <div
            v-for="t in headlines"
            :key="t.name"
            class="grid grid-cols-1 items-center gap-4 py-4 sm:grid-cols-[120px_160px_1fr]"
          >
            <span class="text-small text-navy-60">{{ t.name }}</span>
            <span class="text-small whitespace-pre-line text-navy-60">{{ t.spec }}</span>
            <span :class="t.cls" class="min-w-0 break-words">{{ t.sample }}</span>
          </div>
        </div>

        <h3 class="text-h5 mb-4 mt-12">Body Type</h3>
        <div class="divide-y divide-base-300">
          <div
            v-for="t in bodies"
            :key="t.name"
            class="grid grid-cols-1 items-center gap-4 py-4 sm:grid-cols-[120px_160px_1fr]"
          >
            <span class="text-small text-navy-60">{{ t.name }}</span>
            <span class="text-small whitespace-pre-line text-navy-60">{{ t.spec }}</span>
            <span :class="t.cls">{{ t.sample }}</span>
          </div>
        </div>
      </section>

      <div class="space-y-16">
        <!-- ============================ ESPACES ============================ -->
        <section>
          <h2 class="pretitle mb-6">Space</h2>
          <div class="flex flex-wrap items-end gap-4">
            <div v-for="sp in spaces" :key="sp" class="flex flex-col items-center gap-2">
              <span class="block bg-violet" :style="{ width: sq(sp), height: sq(sp) }"></span>
              <span class="text-small text-navy-60">{{ sp }}px</span>
            </div>
          </div>
        </section>

        <!-- ============================ RAYONS ============================ -->
        <section>
          <h2 class="pretitle mb-6">Radius</h2>
          <div class="flex flex-wrap gap-8">
            <div v-for="r in radii" :key="r.px" class="flex flex-col items-center gap-2">
              <span class="block h-16 w-16 bg-violet" :class="r.cls"></span>
              <span class="text-small text-navy-60">{{ r.px }}px · {{ r.cls }}</span>
            </div>
          </div>
        </section>

        <!-- ============================ ICÔNES ============================ -->
        <section>
          <h2 class="pretitle mb-6">
            Icons <span class="font-normal normal-case text-navy-60">(phosphoricons.com)</span>
          </h2>
          <h3 class="text-h5 mb-3">Regular</h3>
          <div class="flex flex-wrap gap-4 text-violet">
            <component
              :is="ic"
              v-for="(ic, i) in icons"
              :key="'r' + i"
              :size="24"
              weight="regular"
            />
          </div>
          <h3 class="text-h5 mb-3 mt-6">Bold</h3>
          <div class="flex flex-wrap gap-4 text-violet">
            <component :is="ic" v-for="(ic, i) in icons" :key="'b' + i" :size="24" weight="fill" />
          </div>
        </section>

        <!-- ============================ BOUTONS ============================ -->
        <section>
          <h2 class="pretitle mb-6">Buttons</h2>

          <h3 class="text-h5 mb-4">Size</h3>
          <div
            class="grid grid-cols-[100px_repeat(3,auto)] items-center gap-x-6 gap-y-6 overflow-x-auto"
          >
            <span></span>
            <span class="text-small text-navy-60">Small</span>
            <span class="text-small text-navy-60">Medium</span>
            <span class="text-small text-navy-60">Large</span>

            <span class="text-small text-navy-60">Without icon</span>
            <span><button class="btn btn-primary btn-sm">Button</button></span>
            <span><button class="btn btn-primary">Button</button></span>
            <span><button class="btn btn-primary btn-lg">Button</button></span>

            <span class="text-small text-navy-60">With icon</span>
            <span>
              <button class="btn btn-primary btn-sm">
                Button <font-awesome-icon icon="arrow-up-right" />
              </button>
            </span>
            <span>
              <button class="btn btn-primary">
                Button <font-awesome-icon icon="arrow-up-right" />
              </button>
            </span>
            <span>
              <button class="btn btn-primary btn-lg">
                Button <font-awesome-icon icon="arrow-up-right" />
              </button>
            </span>
          </div>

          <h3 class="text-h5 mb-4 mt-12">States</h3>
          <div
            class="grid grid-cols-[100px_repeat(4,auto)] items-center gap-x-6 gap-y-6 overflow-x-auto"
          >
            <span></span>
            <span v-for="st in states" :key="st.label" class="text-small text-navy-60">{{
              st.label
            }}</span>

            <span class="text-small text-navy-60">Solid</span>
            <span v-for="st in states" :key="'s' + st.label">
              <button class="btn btn-primary" :class="st.cls" :disabled="st.disabled">
                Button
              </button>
            </span>

            <span class="text-small text-navy-60">Outline</span>
            <span v-for="st in states" :key="'o' + st.label">
              <button class="btn btn-outline" :class="st.cls" :disabled="st.disabled">
                Button
              </button>
            </span>
          </div>
        </section>
      </div>
    </div>

    <!-- ============================ COULEURS ============================ -->
    <section>
      <h2 class="pretitle mb-6">Colors</h2>
      <div class="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
        <div v-for="c in colors" :key="c.name" class="flex gap-2">
          <div
            class="cut-tr flex h-28 flex-1 flex-col justify-between rounded-md p-3 [--cut:20px]"
            :class="[c.bg, c.text]"
          >
            <span class="text-small font-bold">{{ c.label }}</span>
            <span class="text-small">{{ c.name }}</span>
          </div>
          <div v-if="c.tints" class="flex w-8 flex-col gap-1">
            <span
              v-for="t in c.tints"
              :key="t"
              class="block flex-1 rounded-sm"
              :class="t"
              :title="t"
            ></span>
          </div>
        </div>
      </div>

      <div class="mt-6 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
        <div
          v-for="g in gradients"
          :key="g.cls"
          class="cut-tr-bl flex h-28 items-start p-3 [--cut:20px]"
          :class="[g.cls, g.text]"
        >
          <span class="text-small">Gradient · {{ g.cls }}</span>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import {
  PhArrowUpRight,
  PhCalendar,
  PhCalendarBlank,
  PhChartBar,
  PhChartLineUp,
  PhChartScatter,
  PhDotsNine,
  PhExport,
  PhMapPin,
  PhMonitorPlay,
  PhPresentationChart,
  PhSlidersHorizontal,
  PhSoccerBall,
  PhSquaresFour,
  PhTranslate,
  PhTrophy,
  PhUser,
  PhUserFocus,
  PhUserPlus,
} from '@phosphor-icons/vue'

const headlines = [
  {
    name: 'Title/Header 1',
    spec: 'Mozilla Text\nBold · 64px',
    cls: 'text-h1',
    sample: 'Title/Header 1',
  },
  { name: 'Header 2', spec: 'Mozilla Text\nBold · 32px', cls: 'text-h2', sample: 'Header 2' },
  { name: 'Header 3', spec: 'Mozilla Text\nBold · 24px', cls: 'text-h3', sample: 'Header 3' },
  { name: 'Header 4', spec: 'Mozilla Text\nSemiBold · 18px', cls: 'text-h4', sample: 'Header 4' },
  { name: 'Header 5', spec: 'Mozilla Text\nSemiBold · 16px', cls: 'text-h5', sample: 'Header 5' },
]
const bodies = [
  { name: 'Body Large', spec: 'Mozilla Text\nMedium · 18px', cls: 'text-body-lg', sample: 'Body' },
  { name: 'Main Text', spec: 'Mozilla Text\nRegular · 16px', cls: 'text-body', sample: 'Body' },
  { name: 'Small Text', spec: 'Mozilla Text\nRegular · 12px', cls: 'text-small', sample: 'Body' },
  {
    name: 'Pre Title',
    spec: 'Mozilla Text\nBold · 10px · capitales',
    cls: 'pretitle',
    sample: 'Pre title',
  },
  {
    name: 'Button Text',
    spec: 'Mozilla Text\nBold · 14px',
    cls: 'text-button',
    sample: 'Button Text',
  },
  { name: 'Link', spec: 'Mozilla Text\nBold · 12px · capitales', cls: 'link-ds', sample: 'Link' },
]

const spaces = [4, 8, 12, 16, 20, 24, 32, 40, 48, 64, 80, 96, 128, 256]
/** Carrés proportionnels, plafonnés pour tenir dans la page */
const sq = (px: number) => `${Math.min(px, 96)}px`

const radii = [
  { px: 4, cls: 'rounded-sm' },
  { px: 10, cls: 'rounded-md' },
  { px: 16, cls: 'rounded-lg' },
  { px: 20, cls: 'rounded-xl' },
  { px: 24, cls: 'rounded-2xl' },
]

const icons = [
  PhSquaresFour,
  PhUser,
  PhDotsNine,
  PhSoccerBall,
  PhChartLineUp,
  PhChartScatter,
  PhUserFocus,
  PhCalendar,
  PhTrophy,
  PhPresentationChart,
  PhUserPlus,
  PhArrowUpRight,
  PhSlidersHorizontal,
  PhChartBar,
  PhExport,
  PhMonitorPlay,
  PhTranslate,
  PhCalendarBlank,
  PhMapPin,
]

const states = [
  { label: 'Default', cls: '', disabled: false },
  { label: 'Hover', cls: 'is-hover', disabled: false },
  { label: 'Pressed', cls: 'is-pressed', disabled: false },
  { label: 'Disabled', cls: '', disabled: true },
]

const colors = [
  {
    name: '#06062D',
    label: 'Navy',
    bg: 'bg-navy',
    text: 'text-white',
    tints: ['bg-navy-80', 'bg-navy-60', 'bg-navy-40', 'bg-navy-20'],
  },
  {
    name: '#411AFF',
    label: 'Violet',
    bg: 'bg-violet',
    text: 'text-white',
    tints: ['bg-violet-80', 'bg-violet-60', 'bg-violet-40', 'bg-violet-20'],
  },
  {
    name: '#2FDE97',
    label: 'Green',
    bg: 'bg-green',
    text: 'text-navy',
    tints: ['bg-green-80', 'bg-green-60', 'bg-green-40', 'bg-green-20'],
  },
  { name: '#EBFFF7', label: 'Mint', bg: 'bg-mint border border-base-300', text: 'text-navy' },
  {
    name: '#FF1D1D',
    label: 'Alert',
    bg: 'bg-alert',
    text: 'text-white',
    tints: ['bg-alert-80', 'bg-alert-60', 'bg-alert-40', 'bg-alert-20'],
  },
  {
    name: '#FFC21D',
    label: 'Warning',
    bg: 'bg-warn',
    text: 'text-white',
    tints: ['bg-warn-80', 'bg-warn-60', 'bg-warn-40', 'bg-warn-20'],
  },
]

const gradients = [
  { cls: 'bg-gradient-mint', text: 'text-navy' },
  { cls: 'bg-gradient-aurora', text: 'text-white' },
  { cls: 'bg-gradient-forest', text: 'text-white' },
  { cls: 'bg-gradient-night', text: 'text-white' },
]
</script>
