import { defineStore } from 'pinia'
import { ref } from 'vue'
/** Seuls les thèmes du design system Vinany */
const themes: string[] = ['vinany-light', 'vinany-dark']
export const useThemeStore = defineStore('theme', () => {
  const defaultTheme: string = themes[0]
  // Migration : on bascule une seule fois tout le monde sur le thème Vinany
  const THEME_VERSION = 'vinany-ds'
  if (localStorage.getItem('themeVersion') !== THEME_VERSION) {
    localStorage.removeItem('theme')
    localStorage.setItem('themeVersion', THEME_VERSION)
  }
  const storedTheme: string | null = localStorage.getItem('theme')

  const theme = ref<string>(storedTheme || defaultTheme)

  const applyTheme = (newTheme: string) => {
    if (themes.includes(newTheme)) {
      theme.value = newTheme
      localStorage.setItem('theme', newTheme)
      document.documentElement.setAttribute('data-theme', theme.value)
    } else {
      console.warn(`Theme "${newTheme}" is not available.`)
    }
  }

  const resetTheme = () => {
    applyTheme(defaultTheme)
  }
  applyTheme(theme.value)
  return { theme, applyTheme, resetTheme, availableThemes: themes, defaultTheme }
})
