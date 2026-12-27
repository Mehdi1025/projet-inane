<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<template>
  <section class="conteneur page-404">

    <p class="numero">404</p>

    <h1>Page introuvable</h1>

    <p class="description">
      Désolé, la page que vous recherchez n'existe pas
      ou a été déplacée.
    </p>

    <RouterLink to="/">
      Retour à l'accueil
    </RouterLink>

  </section>
</template>

<style scoped>
.page-404 {
  padding: 80px 20px;
  text-align: center;
}

.numero {
  font-size: 80px;
  font-weight: bold;
  margin: 0;
}

h1 {
  font-size: 32px;
}

.description {
  color: var(--texte-doux);
  margin-bottom: 30px;
}
</style>