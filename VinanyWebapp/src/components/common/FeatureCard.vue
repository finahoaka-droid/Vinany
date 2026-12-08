<template>
  <!--
    Carte « fonctionnalité » façon e-Fanamby :
    - fermée : fond glace, tuile violette, flèche ↗
    - ouverte (survol, focus clavier ou tap sur mobile) : fond violet,
      tuile menthe, flèche ↙, la liste se déplie
  -->
  <li
    class="feature-card cut-card"
    :data-open="isOpen"
    @mouseenter="hovered = true"
    @mouseleave="hovered = false"
    @focusin="focused = true"
    @focusout="onFocusOut"
  >
    <span class="feature-card__tile" aria-hidden="true">
      <font-awesome-icon :icon="icon" />
    </span>

    <div class="feature-card__body">
      <div class="feature-card__head">
        <h3 class="feature-card__title">
          <button
            type="button"
            class="feature-card__btn"
            :aria-expanded="isOpen"
            :aria-controls="panelId"
            @click="toggled = !toggled"
          >
            {{ title }}
          </button>
        </h3>
        <span class="feature-card__arrows" aria-hidden="true">
          <font-awesome-icon
            icon="arrow-up-right"
            class="feature-card__arrow feature-card__arrow--out"
          />
          <font-awesome-icon
            icon="arrow-down-left"
            class="feature-card__arrow feature-card__arrow--in"
          />
        </span>
      </div>

      <p class="feature-card__text">{{ text }}</p>

      <div :id="panelId" class="feature-card__more">
        <div class="feature-card__more-in">
          <ul v-if="items?.length" class="feature-card__list">
            <li v-for="item in items" :key="item">{{ item }}</li>
          </ul>
          <router-link v-if="to" :to="to" class="feature-card__link" :tabindex="isOpen ? 0 : -1">
            {{ cta ?? 'Ouvrir' }} <font-awesome-icon icon="arrow-right" class="feature-card__go" />
          </router-link>
        </div>
      </div>
    </div>
  </li>
</template>

<script setup lang="ts">
import { computed, ref, useId } from 'vue'

defineProps<{
  icon: string
  title: string
  text: string
  items?: string[]
  to?: string
  cta?: string
}>()

const panelId = `feature-${useId()}`
const hovered = ref(false)
const focused = ref(false)
const toggled = ref(false)

const isOpen = computed(() => hovered.value || focused.value || toggled.value)

const onFocusOut = (e: FocusEvent) => {
  const card = e.currentTarget as HTMLElement
  if (!card.contains(e.relatedTarget as Node | null)) focused.value = false
}
</script>

<style scoped>
@reference '@/assets/styles/main.css';

.feature-card {
  display: flex;
  min-height: 320px;
  flex-direction: column;
  padding: 40px 32px;
  background-color: var(--color-ice);
  color: var(--color-navy);
  transition:
    background-color 0.35s ease,
    color 0.3s ease;
  list-style: none;
}
.feature-card[data-open='true'] {
  background-color: var(--color-violet);
  color: var(--color-mint);
}

/* Tuile d'icône */
.feature-card__tile {
  display: grid;
  height: 32px;
  width: 32px;
  place-items: center;
  border-radius: 4px;
  background-color: var(--color-violet);
  color: var(--color-mint);
  font-size: 1rem;
  transition:
    background-color 0.3s,
    color 0.3s;
}
.feature-card[data-open='true'] .feature-card__tile {
  background-color: var(--color-mint);
  color: var(--color-violet);
}

/* Corps poussé vers le bas */
.feature-card__body {
  margin-top: auto;
  padding-top: 20px;
}
.feature-card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 1rem;
}
/* Header 4 — SemiBold 18px */
.feature-card__title {
  @apply text-h4;
}
.feature-card__btn {
  text-align: left;
  cursor: pointer;
}
.feature-card__btn:focus-visible {
  outline: 2px solid currentColor;
  outline-offset: 4px;
  border-radius: 4px;
}

/* Flèches ↗ / ↙ superposées */
.feature-card__arrows {
  position: relative;
  height: 24px;
  width: 24px;
  flex-shrink: 0;
}
.feature-card__arrow {
  position: absolute;
  inset: 0;
  font-size: 24px;
  transition:
    opacity 0.3s,
    transform 0.3s;
}
.feature-card__arrow--out {
  color: var(--color-violet);
}
.feature-card__arrow--in {
  opacity: 0;
  transform: translate(-4px, 4px);
}
.feature-card[data-open='true'] .feature-card__arrow--out {
  opacity: 0;
  transform: translate(4px, -4px);
}
.feature-card[data-open='true'] .feature-card__arrow--in {
  opacity: 1;
  transform: none;
}

/* Main Text — Regular 16px */
.feature-card__text {
  margin-top: 8px;
  max-width: 20rem;
  @apply text-body;
}

/* Liste dépliable (grid 0fr → 1fr) */
.feature-card__more {
  display: grid;
  grid-template-rows: 0fr;
  opacity: 0;
  transition:
    grid-template-rows 0.35s ease,
    opacity 0.3s ease;
}
.feature-card[data-open='true'] .feature-card__more {
  grid-template-rows: 1fr;
  opacity: 1;
}
.feature-card__more-in {
  overflow: hidden;
}
.feature-card__list {
  padding: 24px 0 0;
}
.feature-card__list li {
  position: relative;
  padding-left: 24px;
  @apply text-small;
}
.feature-card__list li + li {
  margin-top: 8px;
}
.feature-card__list li::before {
  content: '';
  position: absolute;
  left: 2px;
  top: 6px;
  height: 6px;
  width: 6px;
  border-radius: 999px;
  background: currentColor;
}
.feature-card__link {
  margin-top: 16px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  @apply link-ds;
}
.feature-card__link:hover .feature-card__go {
  transform: translateX(4px);
}
.feature-card__go {
  transition: transform 0.2s;
}

@media (max-width: 48rem) {
  .feature-card {
    min-height: 240px;
    padding: 32px 24px;
  }
}
</style>
