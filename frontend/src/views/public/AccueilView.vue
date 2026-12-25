<script setup lang="ts">
import EspacesRoles from '@/components/accueil/EspacesRoles.vue'
import HeroAccueil from '@/components/accueil/HeroAccueil.vue'
import OffresRecentes from '@/components/accueil/OffresRecentes.vue'
import ParcoursEtapes from '@/components/accueil/ParcoursEtapes.vue'
</script>

<template>
  <HeroAccueil />
  <main id="contenu">
    <ParcoursEtapes />
    <EspacesRoles />
    <OffresRecentes />
  </main>
</template>
