<script setup lang="ts">
import AppShell, { type EntreeNavigation } from '@/components/layout/AppShell.vue'

const navigation: EntreeNavigation[] = [
  { route: 'mes-offres', libelle: 'Offres', icone: 'pi pi-briefcase' },
  { route: 'candidatures-recruteur', libelle: 'Candidatures', icone: 'pi pi-users' },
  { route: 'entretiens', libelle: 'Entretiens', icone: 'pi pi-calendar' },
  { route: 'tests', libelle: 'Tests', icone: 'pi pi-list-check', aussi: ['corriger-passage'] },
  { route: 'onboardings-mentor', libelle: 'Intégrations', icone: 'pi pi-sitemap', aussi: ['onboarding-dossier-mentor'] },
]
</script>

<template>
  <AppShell variante="laterale" espace="Espace recruteur" :navigation="navigation" />
</template>
