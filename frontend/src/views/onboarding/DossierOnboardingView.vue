<script setup lang="ts">
import { obtenirDossierOnboarding } from '@/api/onboarding'
import DossierOnboardingDetail from '@/components/onboarding/DossierOnboardingDetail.vue'
import { useAuthStore } from '@/stores/auth'
import type { DossierOnboarding } from '@/types'
import axios from 'axios'
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'

// F8 — page d'un dossier d'onboarding (RH : /rh/onboardings/:id ; mentor : /recruteur/onboardings/:id).
const props = defineProps<{ id: string }>()
const auth = useAuthStore()
const estRh = computed(() => auth.utilisateur?.role === 'RH')
const retour = computed(() => ({ name: estRh.value ? 'onboardings-rh' : 'onboardings-mentor' }))
const libelleRetour = computed(() => (estRh.value ? 'Tous les onboardings' : 'Mes intégrations'))

const dossier = ref<DossierOnboarding | null>(null)
const etat = ref<'chargement' | 'pret' | 'introuvable' | 'erreur'>('chargement')

async function charger() {
  etat.value = 'chargement'
  try {
    dossier.value = await obtenirDossierOnboarding(props.id)
    etat.value = 'pret'
  } catch (e) {
    const code = axios.isAxiosError(e) ? e.response?.status : undefined
    etat.value = code === 404 || code === 403 ? 'introuvable' : 'erreur'
  }
}
onMounted(charger)
</script>

<template>
  <section class="page">
    <RouterLink :to="retour" class="retour"><i class="pi pi-arrow-left" aria-hidden="true" /> {{ libelleRetour }}</RouterLink>
    <p v-if="etat === 'chargement'" role="status">Chargement du dossier…</p>
    <p v-else-if="etat === 'introuvable'">Ce dossier n’existe pas ou ne vous est pas attribué.</p>
    <p v-else-if="etat === 'erreur'" role="alert">
      Le dossier n’a pas pu être chargé.
      <button type="button" class="lien-texte" @click="charger">Réessayer</button>
    </p>
    <DossierOnboardingDetail v-else-if="dossier" :dossier="dossier" :est-rh="estRh" @mise-a-jour="dossier = $event" />
  </section>
</template>

<style scoped>
.retour {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 40px;
  margin-bottom: 8px;
  font-weight: 600;
}
.retour:focus-visible {
  outline: 3px solid #0b5c63;
  outline-offset: 2px;
}
.lien-texte {
  border: 0;
  background: none;
  padding: 0;
  font: inherit;
  color: inherit;
  text-decoration: underline;
  cursor: pointer;
}
</style>
