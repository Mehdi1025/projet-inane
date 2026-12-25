<script setup lang="ts">
import { RouterLink } from 'vue-router'
import AppLogo from './AppLogo.vue'

// FAQ, RGPD et mentions légales : pages statiques d'Amira (AM3), routes à ajouter.
const liens = [
  { libelle: 'Offres', cible: '/offres' },
  { libelle: 'FAQ candidat', cible: '/faq' },
  { libelle: 'Données personnelles', cible: '/rgpd' },
  { libelle: 'Mentions légales', cible: '/mentions-legales' },
]
</script>

<template>
  <footer class="pied">
    <div class="conteneur interieur">
      <RouterLink to="/" class="accueil" aria-label="Passerelle, accueil"><AppLogo /></RouterLink>
      <nav aria-label="Pied de page">
        <RouterLink v-for="lien in liens" :key="lien.libelle" :to="lien.cible">{{ lien.libelle }}</RouterLink>
      </nav>
    </div>
  </footer>
</template>

<style scoped>
.pied {
  background: #06282c;
  color: #c4dcdc;
}
.interieur {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 32px;
  align-items: center;
  padding-block: 32px;
}
.accueil {
  color: #fff;
  text-decoration: none;
}
nav {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 24px;
  margin-left: auto;
}
nav a {
  color: #ddebeb;
  min-height: 44px;
  display: inline-flex;
  align-items: center;
  text-decoration: underline;
  font-weight: 400;
}
</style>
