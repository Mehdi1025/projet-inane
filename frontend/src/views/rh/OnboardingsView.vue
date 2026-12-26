<script setup lang="ts">
import { listerDossiersOnboarding } from '@/api/onboarding'
import type { DossierOnboarding } from '@/types'
import { onMounted, ref } from 'vue'

const dossiers = ref<DossierOnboarding[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')

onMounted(async () => {
  try {
    dossiers.value = await listerDossiersOnboarding()
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
})
</script>

<template>
  <section class="page">
    <h1>Onboardings</h1>
    <p class="intro">Dossiers créés après acceptation d'une candidature.</p>

    <p v-if="etat === 'chargement'">Chargement…</p>
    <p v-else-if="etat === 'erreur'">Liste indisponible.</p>
    <p v-else-if="dossiers.length === 0" class="vide">Aucun dossier d'intégration.</p>

    <ul v-else class="liste">
      <li v-for="d in dossiers" :key="d.id">
        <strong>{{ d.employeNom }}</strong> — {{ d.poste }}
        <span>{{ d.statut }} · {{ d.progression }} %</span>
        <span>Documents : {{ d.documentsValides }} / {{ d.documentsTotal }}</span>
        <span v-if="d.mentorNom">Mentor : {{ d.mentorNom }}</span>
        <span v-if="d.dateArrivee">Arrivée : {{ d.dateArrivee }}</span>
      </li>
    </ul>
  </section>
</template>

<style scoped>
.intro {
  color: #64748b;
  margin-top: 0;
}
.liste {
  list-style: none;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.liste li {
  padding: 14px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.vide {
  color: #64748b;
}
</style>