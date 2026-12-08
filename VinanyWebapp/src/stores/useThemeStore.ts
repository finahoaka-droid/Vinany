import { defineStore } from 'pinia'
import { ref } from 'vue'
const themes: string[] = [
  'vinany-light',
  'vinany-dark',
  'genesis-light',
  'genesis-dark',
  'cupcake',
  'bumblebee',
  'emerald',
  'corporate',
  'synthwave',
  'retro',
  'cyberpunk',
  'valentine',
  'halloween',
  'garden',
  'forest',
  'aqua',
  'lofi',
  'pastel',
  'fantasy',
  'wireframe',
  'black',
  'luxury',
  'dracula',
  'cmyk',
  'autumn',
  'business',
  'acid',
  'lemonade',
  'night',
  'coffee',
  'winter',
  'dim',
  'nord',
  'sunset',
  'caramellatte',
  'abyss',
  'silk',
]
export const useThemeStore = defineStore('theme', () => {
  const defaultTheme: string = themes[0]
  // Migration : on bascule une seule fois tout le monde sur le thème Vinany
  const THEME_VERSION = 'vinany-2'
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
