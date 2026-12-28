<template>
  <!--
    Icônes du design system : Phosphor (phosphoricons.com), Regular ou Bold.
    Ce composant remplace <font-awesome-icon> dans toute l'application :
    les anciens noms Font Awesome (« fas fa-gear », « fa-solid fa-trash »,
    ['fas', 'user']…) sont traduits vers l'icône Phosphor équivalente.
    Si un nom n'a pas d'équivalent, l'icône Font Awesome d'origine s'affiche.
  -->
  <component
    :is="phosphor"
    v-if="phosphor"
    :weight="weight"
    size="1em"
    class="ph-icon"
    :class="{ 'animate-spin': spin || name === 'spinner' }"
    aria-hidden="true"
  />
  <FontAwesomeIcon v-else :icon="icon" :spin="spin" />
</template>

<script setup lang="ts">
import { computed, type Component } from 'vue'
import { FontAwesomeIcon } from '@fortawesome/vue-fontawesome'
import {
  PhArrowCounterClockwise,
  PhArrowDown,
  PhArrowDownLeft,
  PhArrowDownRight,
  PhArrowLeft,
  PhArrowRight,
  PhArrowSquareOut,
  PhArrowUp,
  PhArrowUpRight,
  PhArrowsDownUp,
  PhBrain,
  PhCalendarDots,
  PhCaretDown,
  PhCaretLeft,
  PhCaretRight,
  PhCaretUp,
  PhChartBar,
  PhChartBarHorizontal,
  PhChartLine,
  PhChatsCircle,
  PhCheck,
  PhCheckCircle,
  PhCircleNotch,
  PhClock,
  PhCloudArrowDown,
  PhCpu,
  PhDatabase,
  PhDotsThreeVertical,
  PhEraser,
  PhEye,
  PhEyeSlash,
  PhFileCsv,
  PhFileXls,
  PhFilmStrip,
  PhFunnel,
  PhGear,
  PhGlobe,
  PhGridFour,
  PhHeart,
  PhHouse,
  PhImage,
  PhImages,
  PhInfo,
  PhLightbulb,
  PhLink,
  PhList,
  PhMagicWand,
  PhMedal,
  PhNotePencil,
  PhPenNib,
  PhPencilSimple,
  PhPlay,
  PhPlug,
  PhPlus,
  PhRobot,
  PhSignOut,
  PhSlidersHorizontal,
  PhSortAscending,
  PhSortDescending,
  PhStack,
  PhTable,
  PhTarget,
  PhTranslate,
  PhTrash,
  PhTreeStructure,
  PhTrendUp,
  PhTrophy,
  PhUser,
  PhVideoCamera,
  PhWarning,
  PhWarningCircle,
  PhX,
} from '@phosphor-icons/vue'

type IconInput = string | string[] | { iconName?: string; prefix?: string }

const props = withDefaults(
  defineProps<{
    icon: IconInput
    /** Graisse Phosphor : Regular et Bold (pleine) dans la planche */
    weight?: 'regular' | 'bold' | 'fill'
    spin?: boolean
  }>(),
  { weight: 'regular', spin: false },
)

/** Nom Font Awesome → icône Phosphor */
const MAP: Record<string, Component> = {
  'arrow-down': PhArrowDown,
  'arrow-left': PhArrowLeft,
  'arrow-right': PhArrowRight,
  'arrow-up': PhArrowUp,
  'arrow-up-right': PhArrowUpRight,
  'arrow-up-right-from-square': PhArrowSquareOut,
  'arrow-down-left': PhArrowDownLeft,
  'arrow-down-right': PhArrowDownRight,
  'arrow-right-from-bracket': PhSignOut,
  'arrow-trend-up': PhTrendUp,
  bars: PhList,
  brain: PhBrain,
  bullseye: PhTarget,
  'calendar-days': PhCalendarDots,
  'chart-bar': PhChartBarHorizontal,
  'chart-column': PhChartBar,
  'chart-line': PhChartLine,
  check: PhCheck,
  'chevron-down': PhCaretDown,
  'chevron-left': PhCaretLeft,
  'chevron-right': PhCaretRight,
  'chevron-up': PhCaretUp,
  'circle-check': PhCheckCircle,
  'circle-exclamation': PhWarningCircle,
  'circle-info': PhInfo,
  'info-circle': PhInfo,
  clock: PhClock,
  'cloud-arrow-down': PhCloudArrowDown,
  comments: PhChatsCircle,
  database: PhDatabase,
  'diagram-project': PhTreeStructure,
  'ellipsis-vertical': PhDotsThreeVertical,
  eraser: PhEraser,
  'external-link': PhArrowSquareOut,
  eye: PhEye,
  'eye-slash': PhEyeSlash,
  'file-csv': PhFileCsv,
  'file-excel': PhFileXls,
  filter: PhFunnel,
  gear: PhGear,
  globe: PhGlobe,
  heart: PhHeart,
  home: PhHouse,
  image: PhImage,
  images: PhImages,
  language: PhTranslate,
  'layer-group': PhStack,
  lightbulb: PhLightbulb,
  link: PhLink,
  medal: PhMedal,
  microchip: PhCpu,
  pen: PhPencilSimple,
  'pen-nib': PhPenNib,
  'pen-to-square': PhNotePencil,
  'photo-film': PhFilmStrip,
  play: PhPlay,
  plug: PhPlug,
  plus: PhPlus,
  robot: PhRobot,
  sliders: PhSlidersHorizontal,
  sort: PhArrowsDownUp,
  'sort-down': PhSortDescending,
  'sort-up': PhSortAscending,
  spinner: PhCircleNotch,
  table: PhTable,
  'table-cells': PhGridFour,
  trash: PhTrash,
  'triangle-exclamation': PhWarning,
  trophy: PhTrophy,
  undo: PhArrowCounterClockwise,
  user: PhUser,
  video: PhVideoCamera,
  'wand-magic-sparkles': PhMagicWand,
  xmark: PhX,
}

/** Extrait le nom de l'icône, quel que soit le format reçu */
const name = computed(() => {
  const i = props.icon
  let raw = ''
  if (Array.isArray(i)) raw = i[i.length - 1] ?? ''
  else if (typeof i === 'object' && i) raw = i.iconName ?? ''
  else raw = (String(i).trim().split(/\s+/).pop() ?? '').trim()
  return raw.replace(/^fa-/, '')
})

const phosphor = computed<Component | undefined>(() => MAP[name.value])
</script>

<style scoped>
.ph-icon {
  display: inline-block;
  flex-shrink: 0;
  vertical-align: -0.125em;
}
</style>
