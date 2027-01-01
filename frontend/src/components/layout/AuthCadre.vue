<script setup lang="ts">
import HeroScene from '@/components/accueil/HeroScene.vue'
import { RouterLink } from 'vue-router'
import AppLogo from './AppLogo.vue'

// Cadre des écrans de compte (maquette « Connexion ») :
// à gauche la scène de la passerelle, à droite le formulaire.
defineProps<{ titre: string; sousTitre?: string }>()
</script>

<template>
  <div class="cadre-auth">
    <aside class="panneau">
      <RouterLink to="/" class="marque" aria-label="Passerelle, accueil"><AppLogo /></RouterLink>
      <div class="accroche">
        <p class="grand">Un seul parcours, du CV au premier jour</p>
        <p class="petit">Candidats, recruteurs et RH suivent les mêmes étapes, au même endroit.</p>
      </div>
      <div class="scene-auth"><HeroScene /></div>
    </aside>
    <main id="contenu" class="zone-formulaire" tabindex="-1">
      <div class="formulaire-auth page auth-page">
        <h1>{{ titre }}</h1>
        <p v-if="sousTitre" class="sous-titre">{{ sousTitre }}</p>
        <slot />
      </div>
    </main>
  </div>
</template>

<style scoped>
.cadre-auth {
  color-scheme: light;
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  background: #fff;
  color: var(--p-texte);
}
.panneau {
  position: relative;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: var(--p-nuit);
  color: #fff;
  padding: 40px clamp(24px, 5vw, 64px) 0;
}
.marque {
  color: #fff;
  align-self: flex-start;
}
.accroche {
  margin-top: clamp(48px, 14vh, 140px);
}
.grand {
  margin: 0;
  font: 650 clamp(34px, 4.2vw, 60px) / 1.05 var(--p-police-titre);
  letter-spacing: -0.02em;
  max-width: 15ch;
  text-wrap: balance;
}
.petit {
  margin: 20px 0 0;
  font-size: 18px;
  color: #c4dcdc;
  max-width: 44ch;
}
.scene-auth {
  margin: auto calc(-1 * clamp(24px, 5vw, 64px)) 0;
}
.zone-formulaire {
  display: grid;
  place-items: center;
  padding: 48px clamp(20px, 5vw, 72px);
}
.zone-formulaire:focus {
  outline: none;
}
.formulaire-auth {
  width: 100%;
  max-width: 480px;
}
.formulaire-auth :deep(h1) {
  font-size: clamp(30px, 3vw, 40px);
}
.sous-titre {
  margin: 0 0 28px;
  color: var(--p-texte-doux);
  font-size: 17px;
}
@media (max-width: 900px) {
  .cadre-auth {
    grid-template-columns: minmax(0, 1fr);
    grid-template-rows: auto 1fr;
  }
  .panneau {
    padding: 20px 20px 24px;
  }
  .accroche {
    margin-top: 20px;
  }
  .grand {
    font-size: 26px;
  }
  .petit,
  .scene-auth {
    display: none;
  }
  .zone-formulaire {
    place-items: start center;
    padding-top: 32px;
  }
}
</style>
