import { createPinia } from 'pinia'
import { definePreset } from '@primevue/themes'
import Aura from '@primevue/themes/aura'
import PrimeVue from 'primevue/config'
import 'primeicons/primeicons.css'
import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import './style.css'
import './assets/charte.css'

// Couleur principale de la charte (pétrole) pour tous les composants PrimeVue.
const Passerelle = definePreset(Aura, {
  semantic: {
    primary: {
      50: '#eef7f6',
      100: '#dcedec',
      200: '#b5d8d7',
      300: '#86bdbd',
      400: '#4f9aa0',
      500: '#1f7a80',
      600: '#0b5c63',
      700: '#0a4a50',
      800: '#0a3f45',
      900: '#06282c',
      950: '#041b1e',
    },
  },
})

const app = createApp(App)

app.use(createPinia())
app.use(router)
app.use(PrimeVue, {
  theme: {
    preset: Passerelle,
  },
})

app.mount('#app')