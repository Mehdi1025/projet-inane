<script setup lang="ts">
import ContenuMarkdown from '@/components/ContenuMarkdown.vue'
import texte from '@/content/am9-faq.md?raw'
</script>

<template>
  <div>
    <div class="conteneur entete-page">
      <h1>FAQ candidat</h1>
    </div>
    <ContenuMarkdown :source="texte" />
  </div>
</template>

<style scoped>
.entete-page {
  padding-top: clamp(24px, 4vw, 40px);
}
.entete-page h1 {
  margin: 0;
}
</style>