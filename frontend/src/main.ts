import { createPinia } from 'pinia'
import { definePreset } from '@primevue/themes'
import Aura from '@primevue/themes/aura'
import PrimeVue from 'primevue/config'
// Polices servies par l'application (pas d'appel à Google Fonts : pas de transfert d'IP, cf. RGPD).
import '@fontsource-variable/bricolage-grotesque/opsz.css'
import '@fontsource-variable/figtree'
import 'primeicons/primeicons.css'
import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import './style.css'
import './assets/charte.css'

// Couleur principale de la charte (pétrole) pour tous les composants PrimeVue.
const Passerelle = definePreset(Aura, {
  primitive: {
    // Rayons de la maquette : 10 px pour les contrôles, 16 px pour les surfaces.
    borderRadius: { none: '0', xs: '4px', sm: '8px', md: '10px', lg: '16px', xl: '20px' },
  },
  semantic: {
    focusRing: { width: '3px', style: 'solid', color: '{primary.600}', offset: '2px' },
    formField: { paddingX: '0.875rem', paddingY: '0.625rem' },
    colorScheme: {
      light: {
        // Boutons principaux en pétrole #0B5C63 (contraste 7,7), survol en pétrole nuit.
        primary: { color: '{primary.600}', contrastColor: '#ffffff', hoverColor: '{primary.800}', activeColor: '{primary.900}' },
        highlight: { background: '{primary.50}', focusBackground: '{primary.100}', color: '{primary.700}', focusColor: '{primary.800}' },
        formField: { borderColor: '#7f9a9b', hoverBorderColor: '#0b5c63', color: '#10262b' },
        text: { color: '#10262b', mutedColor: '#4a6166' },
      },
    },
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
    // Le reste de l'application est en clair : PrimeVue ne passe pas en sombre tout seul.
    options: { darkModeSelector: '.passerelle-sombre' },
  },
})

app.mount('#app')