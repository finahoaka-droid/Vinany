import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'
import tailwindcss from '@tailwindcss/vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue(), vueDevTools(), tailwindcss()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    // Une seule origine pour l'interface et l'API : le cookie de session SameSite=Lax est envoyé.
    proxy: {
      '/vinany': { target: process.env.VINANY_API_ORIGIN || 'http://127.0.0.1:9000' },
    },
  },
})
