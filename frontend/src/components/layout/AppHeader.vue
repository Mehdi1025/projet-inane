<script setup lang="ts">
import { useAuthStore } from '@/stores/auth'
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import AppLogo from './AppLogo.vue'

const auth = useAuthStore()

const liens = [
  { libelle: 'Offres', cible: { name: 'offres' } },
  { libelle: 'Le parcours', cible: { name: 'accueil', hash: '#parcours' } },
  { libelle: 'Espace recruteur', cible: { name: 'connexion' } },
]

// Connecté : le bouton mène à son espace ; sinon, à la connexion.
const boutonCompte = computed(() =>
  auth.estConnecte && auth.utilisateur
    ? { libelle: 'Mon espace', cible: auth.espacePourRole(auth.utilisateur.role) }
    : { libelle: 'Se connecter', cible: '/connexion' },
)

const ouvert = ref(false)
const libelleMenu = computed(() => (ouvert.value ? 'Fermer le menu' : 'Ouvrir le menu'))
const iconeMenu = computed(() => (ouvert.value ? 'pi pi-times' : 'pi pi-bars'))

// Le menu mobile se referme dès qu'on change de page ou de section.
const route = useRoute()
watch(
  () => route.fullPath,
  () => (ouvert.value = false),
)
</script>

<template>
  <header class="entete conteneur" :class="{ ouvert }">
    <RouterLink to="/" class="accueil" aria-label="Passerelle, accueil"><AppLogo /></RouterLink>

    <button
      type="button"
      class="burger"
      :aria-expanded="ouvert"
      aria-controls="menu-principal"
      :aria-label="libelleMenu"
      @click="ouvert = !ouvert"
    >
      <i :class="iconeMenu" aria-hidden="true" />
    </button>

    <nav id="menu-principal" class="menu" aria-label="Navigation principale">
      <RouterLink v-for="lien in liens" :key="lien.libelle" :to="lien.cible">{{ lien.libelle }}</RouterLink>
    </nav>

    <RouterLink :to="boutonCompte.cible" class="btn btn-clair compte">{{ boutonCompte.libelle }}</RouterLink>
  </header>
</template>

<style scoped>
.entete {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px 28px;
  padding-block: 16px;
  color: #fff;
}
.accueil {
  color: #fff;
  text-decoration: none;
}
.menu {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}
.menu a {
  color: #ddebeb;
  text-decoration: none;
  font-weight: 600;
  min-height: 44px;
  padding: 0 14px;
  display: inline-flex;
  align-items: center;
  border-radius: var(--rayon);
}
.menu a:hover {
  background: #165158;
  color: #fff;
}
.burger {
  display: none;
  margin-left: auto;
  width: 44px;
  height: 44px;
  border-radius: var(--rayon);
  border: 1px solid #6fa3a7;
  background: transparent;
  color: #fff;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  font-size: 18px;
}
@media (max-width: 760px) {
  .burger {
    display: inline-flex;
  }
  .menu,
  .compte {
    display: none;
    flex-basis: 100%;
  }
  .ouvert .menu {
    display: flex;
    flex-direction: column;
  }
  .ouvert .compte {
    display: inline-flex;
  }
}
</style>
