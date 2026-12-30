
<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<template>
  <section class="conteneur page">
    <h1>Mentions légales</h1>

    <p class="introduction">
      Passerelle est une plateforme numérique dédiée à la
      gestion du recrutement, au suivi des candidatures
      et à l'intégration des nouveaux collaborateurs.
    </p>

    <section>
      <h2>Éditeur du site</h2>
      <p>Nom de la plateforme : Passerelle</p>
      <p>Responsable de l'édition : Mehdi BACHIRI</p>
      <p>Équipe de développement : Amira YAHIOUI, Mehdi BACHIRI, Mouhammed CHOUADRA, Ala JILANI</p>
    </section>

    <section>
      <h2>Hébergement</h2>
      <p>
        La plateforme utilise une architecture web
        composée d'une interface utilisateur Vue.js,
        d'un serveur Spring Boot et d'une base de
        données PostgreSQL hébergée sur Supabase.
      </p>
      <p>Région de la base de données : eu-west-2.</p>
      <p>L'application fonctionne actuellement en local.</p>
    </section>

    <section>
      <h2>Propriété intellectuelle</h2>
      <p>
        Les éléments graphiques, les contenus et les
        fonctionnalités de Passerelle sont destinés
        à l'utilisation de la plateforme.
      </p>
    </section>

    <section>
  <h2>Contact</h2>
  <p>Équipe Passerelle</p>
  <p>E-mail : contact@passerelle.com</p>
  <p>Référente pour les données personnelles : Amira YAHIAOUI</p>
  <p>E-mail : confidentialite@passerelle.com</p>
</section>

    <section>
      <h2>Protection des données personnelles</h2>
      <p>
        Pour connaître les modalités de traitement
        de vos données personnelles, consultez notre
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
