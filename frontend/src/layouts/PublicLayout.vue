<script setup lang="ts">
import AppFooter from '@/components/layout/AppFooter.vue'
import AppHeader from '@/components/layout/AppHeader.vue'
import { computed } from 'vue'
import { RouterView, useRoute } from 'vue-router'

// La page d'accueil intègre l'en-tête à son grand bandeau (meta.pleinePage).
// Les autres pages publiques ont un bandeau simple au-dessus de leur contenu.
const route = useRoute()
const pleinePage = computed(() => Boolean(route.meta.pleinePage))
// Les écrans de compte (connexion…) occupent tout l'écran, sans pied de page.
const sansPied = computed(() => Boolean(route.meta.sansPied))
</script>

<template>
  <div class="charte layout-public">
    <a class="lien-evitement" href="#contenu">Aller au contenu</a>
    <RouterView v-if="pleinePage" />
    <template v-else>
      <div class="bandeau"><AppHeader /></div>
      <main id="contenu" class="contenu-public">
        <RouterView />
      </main>
    </template>
    <AppFooter v-if="!sansPied" />
  </div>
</template>

<style scoped>
.layout-public {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}
.bandeau {
  background: var(--nuit);
}
.contenu-public {
  flex: 1;
}
.lien-evitement {
  position: absolute;
  left: 12px;
  top: -80px;
  z-index: 10;
  background: var(--or);
  color: #2b1e00;
  padding: 12px 16px;
  border-radius: var(--rayon);
}
.lien-evitement:focus {
  top: 12px;
}
</style>
