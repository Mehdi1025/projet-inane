<script setup lang="ts">
import { useAuthStore } from '@/stores/auth'
import { computed } from 'vue'
import { RouterLink } from 'vue-router'

// Affichée pour toute adresse qui ne correspond à aucune route.
const auth = useAuthStore()
const retour = computed(() =>
  auth.estConnecte && auth.utilisateur
    ? { libelle: 'Retour à mon espace', cible: auth.espacePourRole(auth.utilisateur.role) }
    : { libelle: 'Retour à l’accueil', cible: '/' },
)
</script>

<template>
  <section class="conteneur introuvable">
    <h1>Page introuvable</h1>
    <p>Cette adresse ne correspond à aucune page. Elle a peut-être été déplacée ou mal recopiée.</p>
    <div class="actions">
      <RouterLink :to="retour.cible" class="btn btn-or">{{ retour.libelle }}</RouterLink>
      <RouterLink :to="{ name: 'offres' }">Voir les offres</RouterLink>
    </div>
  </section>
</template>

<style scoped>
.introuvable {
  padding-block: 72px;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 16px;
}
h1 {
  font-size: clamp(32px, 4vw, 48px);
}
p {
  margin: 0;
  max-width: 60ch;
  color: var(--texte-doux);
}
.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 24px;
  align-items: center;
}
.actions a:not(.btn) {
  text-decoration: underline;
}
</style>
