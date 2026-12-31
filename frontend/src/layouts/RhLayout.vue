<script setup lang="ts">
import AppShell, { type EntreeNavigation } from '@/components/layout/AppShell.vue'

const navigation: EntreeNavigation[] = [
  { route: 'tableau-de-bord', libelle: 'Tableau de bord', icone: 'pi pi-th-large' },
  { route: 'offres-rh', libelle: 'Offres', icone: 'pi pi-briefcase' },
  { route: 'onboardings-rh', libelle: 'Intégrations', icone: 'pi pi-sitemap', aussi: ['onboarding-dossier-rh'] },
  { route: 'utilisateurs', libelle: 'Utilisateurs', icone: 'pi pi-users' },
]
</script>

<template>
  <AppShell variante="laterale" espace="Espace RH" :navigation="navigation" />
</template>
