
<script setup lang="ts">
import ContenuMarkdown from '@/components/ContenuMarkdown.vue'
import texteBrut from '@/content/am9-rgpd.md?raw'

const texte = texteBrut.replace(/\r\n?/g, '\n')
</script>

<template>
  <div class="page-rgpd">
    <div class="conteneur entete-page">
      <h1>Données personnelles</h1>
      <p class="intro">
        Découvrez comment Passerelle collecte,
        utilise et protège vos données personnelles.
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
  margin: 0 0 12px;
}

.intro {
  margin: 0;
  color: var(--texte-doux);
  max-width: 65ch;
  line-height: 1.7;
}

.page-rgpd :deep(.contenu-md) {
  padding-top: 24px;
  padding-bottom: 48px;
  gap: 30px;
}

.page-rgpd :deep(.bloc h2) {
  margin-bottom: 16px;
}

.page-rgpd :deep(.bloc p) {
  margin-bottom: 16px;
  line-height: 1.8;
}
</style>
