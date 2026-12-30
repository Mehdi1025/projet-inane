<script setup lang="ts">
import ClocheNotifications from '@/components/notifications/ClocheNotifications.vue'
import { useAuthStore } from '@/stores/auth'
import { useNotificationsStore } from '@/stores/notifications'
import { RouterLink, RouterView, useRouter } from 'vue-router'

const auth = useAuthStore()
const notifications = useNotificationsStore()
const router = useRouter()

function seDeconnecter() {
  notifications.reinitialiser()
  auth.deconnecter()
  void router.push({ name: 'connexion' })
}
</script>

<template>
  <div class="layout">
    <header class="barre">
      <span class="logo">Espace recruteur</span>
      <nav>
        <RouterLink :to="{ name: 'mes-offres' }">Mes offres</RouterLink>
        <RouterLink :to="{ name: 'candidatures-recruteur' }">Candidatures</RouterLink>
        <RouterLink :to="{ name: 'onboardings-mentor' }">Intégrations</RouterLink>
        <RouterLink :to="{ name: 'entretiens' }">Entretiens</RouterLink>
        <RouterLink :to="{ name: 'tests' }">Tests</RouterLink>
        <ClocheNotifications />
        <button type="button" class="lien" @click="seDeconnecter">Déconnexion</button>
      </nav>
    </header>
    <main class="contenu">
      <RouterView />
    </main>
  </div>
</template>