<template>
  <span class="inline-flex items-center gap-2.5 select-none" :aria-label="$t('projectName')">
    <!-- Monogramme « V! » -->
    <svg
      :width="size"
      :height="(Number(size) * 24) / 28"
      viewBox="0 0 28 24"
      fill="currentColor"
      aria-hidden="true"
      class="shrink-0"
    >
      <polygon points="0.5,3 5,3 10.6,21 6.1,21" />
      <polygon points="14.2,3 18.7,3 12.9,21 8.4,21" />
      <polygon points="21.4,2 26,2 23,15 18.6,15" />
      <polygon points="18,17.4 22.4,17.4 21.6,21.2 17.2,21.2" />
    </svg>
    <span
      v-if="withText"
      class="font-bold uppercase tracking-[0.14em] leading-none"
      :class="textClass"
      >{{ $t('projectName') }}</span
    >
  </span>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    size?: string
    withText?: boolean
    textClass?: string
  }>(),
  { size: '28', withText: false, textClass: 'text-lg' },
)
</script>
