import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import { createPinia } from 'pinia'
import '@fontsource/mozilla-text/400.css'
import '@fontsource/mozilla-text/500.css'
import '@fontsource/mozilla-text/600.css'
import '@fontsource/mozilla-text/700.css'
import '@/assets/styles/main.css'
import { library } from '@fortawesome/fontawesome-svg-core'
import PhosphorIcon from '@/components/icons/PhosphorIcon.vue'
import { fas } from '@fortawesome/free-solid-svg-icons'
import { far } from '@fortawesome/free-regular-svg-icons'
import { fab } from '@fortawesome/free-brands-svg-icons'
import i18n from '@/config/i18n.ts'

library.add(fas, far, fab)
const pinia = createPinia()
const app = createApp(App)

// Icônes du design system : Phosphor (les noms Font Awesome existants sont traduits)
app.component('font-awesome-icon', PhosphorIcon)
// Pinia d'abord : les gardes du routeur lisent la session
app.use(pinia)
app.use(i18n)
app.use(router)
app.mount('#app')
