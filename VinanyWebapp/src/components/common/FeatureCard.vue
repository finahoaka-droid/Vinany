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
          <svg class="feature-card__arrow feature-card__arrow--out" viewBox="0 0 24 24">
            <path d="M6 18 18 6M8 6h10v10" />
          </svg>
          <svg class="feature-card__arrow feature-card__arrow--in" viewBox="0 0 24 24">
            <path d="M18 6 6 18M16 18H6V8" />
          </svg>
        </span>
      </div>

      <p class="feature-card__text">{{ text }}</p>

      <div :id="panelId" class="feature-card__more">
        <div class="feature-card__more-in">
          <ul v-if="items?.length" class="feature-card__list">
            <li v-for="item in items" :key="item">{{ item }}</li>
          </ul>
          <router-link v-if="to" :to="to" class="feature-card__link" :tabindex="isOpen ? 0 : -1">
            {{ cta ?? 'Ouvrir' }} <span aria-hidden="true">→</span>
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
  min-height: 325px;
  flex-direction: column;
  padding: 42px 38px;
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
  height: 34px;
  width: 34px;
  place-items: center;
  border-radius: 4px;
  background-color: var(--color-violet);
  color: var(--color-mint);
  font-size: 0.95rem;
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
.feature-card__title {
  font-size: 1.25rem;
  font-weight: 700;
  line-height: 1.5rem;
  letter-spacing: -0.01em;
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
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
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

.feature-card__text {
  margin-top: 9px;
  max-width: 20rem;
  font-size: 0.875rem;
  line-height: 1.0625rem;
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
  padding: 27px 0 2px;
}
.feature-card__list li {
  position: relative;
  padding-left: 27px;
  font-size: 0.75rem;
  line-height: 1.0625rem;
}
.feature-card__list li + li {
  margin-top: 6px;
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
  gap: 0.5rem;
  font-size: 0.8125rem;
  font-weight: 700;
}
.feature-card__link:hover span {
  transform: translateX(3px);
}
.feature-card__link span {
  transition: transform 0.2s;
}

@media (max-width: 48rem) {
  .feature-card {
    min-height: 240px;
    padding: 32px 28px;
  }
}
</style>
