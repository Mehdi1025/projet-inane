<script setup lang="ts">
import { useAuthStore } from '@/stores/auth'
import { RouterLink, RouterView, useRouter } from 'vue-router'

const auth = useAuthStore()
const router = useRouter()

function seDeconnecter() {
  auth.deconnecter()
  void router.push({ name: 'connexion' })
}
</script>

<template>
  <div class="layout">
    <header class="barre">
      <span class="logo">Espace RH</span>
      <nav>
        <RouterLink :to="{ name: 'tableau-de-bord' }">Tableau de bord</RouterLink>
        <RouterLink :to="{ name: 'offres-rh' }">Offres</RouterLink>
        <RouterLink :to="{ name: 'utilisateurs' }">Utilisateurs</RouterLink>
        <RouterLink :to="{ name: 'onboardings-rh' }">Onboardings</RouterLink>
        <button type="button" class="lien" @click="seDeconnecter">Déconnexion</button>
      </nav>
    </header>
    <main class="contenu">
      <RouterView />
    </main>
  </div>
</template>