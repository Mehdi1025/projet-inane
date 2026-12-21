<script setup lang="ts">
import { RouterLink, RouterView } from 'vue-router'
</script>

<template>
  <div class="layout">
    <header class="barre">
      <RouterLink to="/" class="logo">Recrutement</RouterLink>
      <nav>
        <RouterLink to="/">Offres</RouterLink>
        <RouterLink to="/connexion">Connexion</RouterLink>
        <RouterLink to="/inscription">Inscription</RouterLink>
      </nav>
    </header>
    <main class="contenu">
      <RouterView />
    </main>
  </div>
</template>