<script setup lang="ts">
import ContenuMarkdown from '@/components/ContenuMarkdown.vue'
import texte from '@/content/am9-rgpd.md?raw'
</script>

<template>
  <div>
    <div class="conteneur entete-page">
      <h1>Données personnelles</h1>
      <p class="intro">
        Document AM9 — à compléter (hébergeur, contact DPO, fournisseur IA) avant mise en production.
      </p>
    </div>
    <ContenuMarkdown :source="texte" />
  </div>
</template>

<style scoped>
.entete-page {
  padding-top: clamp(24px, 4vw, 40px);
}
.entete-page h1 {
  margin: 0 0 8px;
}
.intro {
  margin: 0;
  color: var(--texte-doux);
  max-width: 58ch;
}
</style>