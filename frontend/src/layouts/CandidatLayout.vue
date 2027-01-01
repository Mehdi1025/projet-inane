<script setup lang="ts">
import AppShell, { type EntreeNavigation } from '@/components/layout/AppShell.vue'

const navigation: EntreeNavigation[] = [
  { route: 'mes-candidatures', libelle: 'Mes candidatures', icone: 'pi pi-inbox', aussi: ['detail-candidature'] },
  { route: 'mes-tests', libelle: 'Mes tests', icone: 'pi pi-list-check', aussi: ['passer-test'] },
  { route: 'conseils-ia', libelle: 'Conseils', icone: 'pi pi-sparkles' },
  { route: 'onboarding-candidat', libelle: 'Mon intégration', icone: 'pi pi-sitemap' },
]
</script>

<template>
  <AppShell variante="haut" espace="Espace candidat" :navigation="navigation" />
</template>
