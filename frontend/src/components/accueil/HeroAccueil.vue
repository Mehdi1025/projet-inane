<script setup lang="ts">
import { RouterLink } from 'vue-router'
import AppHeader from '@/components/layout/AppHeader.vue'
import HeroScene from './HeroScene.vue'
</script>

<template>
  <div class="hero">
    <AppHeader />
    <div class="conteneur haut">
      <h1>De la candidature<br />à votre premier jour</h1>
      <div class="intro">
        <p>Postulez une fois, puis suivez chaque étape au même endroit : test, entretien, décision et accueil dans l’équipe.</p>
        <div class="actions">
          <RouterLink :to="{ name: 'offres' }" class="btn btn-or">Voir les offres</RouterLink>
          <RouterLink :to="{ name: 'connexion' }" class="btn btn-contour">Suivre ma candidature</RouterLink>
        </div>
      </div>
    </div>
    <HeroScene />
  </div>
</template>

<style scoped>
.hero { background: var(--nuit); color: #fff; overflow: hidden; }
.haut { display: flex; flex-wrap: wrap; gap: 28px 72px; align-items: flex-end; padding-top: clamp(28px, 6vw, 56px); }
h1 { flex: 3 1 600px; font-size: clamp(38px, 5vw, 68px); line-height: 0.98; letter-spacing: -0.03em; }
.intro { flex: 2 1 320px; display: flex; flex-direction: column; gap: 22px; padding-bottom: 8px; }
.intro p { margin: 0; font-size: 19px; color: #d3e5e5; max-width: 44ch; }
.actions { display: flex; flex-wrap: wrap; gap: 12px; }
</style>
