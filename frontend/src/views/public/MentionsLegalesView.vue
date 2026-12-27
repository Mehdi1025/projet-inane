<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<template>
  <section class="conteneur page">
    <h1>Mentions légales</h1>

    <p class="introduction">
      Passerelle est une application web de recrutement
      et d'intégration développée dans le cadre d'un
      projet universitaire.
    </p>

    <section>
      <h2>Éditeur du site</h2>
      <p>Projet Passerelle – Équipe de développement étudiante.</p>
      <p>Identité et coordonnées de l'éditeur en cours de validation.</p>
    </section>

    <section>
      <h2>Hébergement</h2>
      <p>La base de données utilise Supabase.</p>
      <p>Les informations relatives à l'hébergement de
        l'application restent à confirmer.</p>
    </section>

    <section>
      <h2>Contact</h2>
      <p>L'adresse de contact officielle est en cours de validation.</p>
    </section>

    <section>
      <h2>Protection des données personnelles</h2>
      <p>
        Pour en savoir plus sur le traitement des données
        personnelles, consultez notre
        <RouterLink to="/rgpd">
          politique de confidentialité.
        </RouterLink>
      </p>
    </section>
  </section>
</template>

<style scoped>
.page {
  max-width: 900px;
  padding-block: clamp(24px, 4vw, 48px);
}

h1 {
  font-size: 32px;
  margin-bottom: 24px;
}

.introduction {
  margin-bottom: 32px;
}

.page section {
  margin-bottom: 28px;
}

.page h2 {
  font-size: 22px;
  margin-bottom: 12px;
}

.page p {
  color: var(--texte-doux);
  line-height: 1.7;
}
</style>