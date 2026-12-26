<script setup lang="ts">
import { annulerEntretien, calendrierEntretiens } from '@/api/entretien'
import type { Entretien } from '@/types'
import { onMounted, ref } from 'vue'

const entretiens = ref<Entretien[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')

function formater(iso: string) {
  return new Date(iso).toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' })
}

async function charger() {
  const du = new Date().toISOString()
  const au = new Date(Date.now() + 60 * 24 * 3600 * 1000).toISOString()
  try {
    entretiens.value = await calendrierEntretiens(du, au)
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
}

onMounted(() => void charger())

async function annuler(id: string) {
  await annulerEntretien(id)
  await charger()
}

const libelleStatut: Record<Entretien['statut'], string> = {
  PLANIFIE: 'Planifié',
  TERMINE: 'Terminé',
  ANNULE: 'Annulé',
}
</script>

<template>
  <section class="page">
    <h1>Entretiens</h1>
    <p class="intro">Calendrier des 60 prochains jours. Planifiez depuis l’onglet Candidatures.</p>

    <p v-if="etat === 'chargement'">Chargement…</p>
    <p v-else-if="etat === 'erreur'">Calendrier indisponible.</p>
    <p v-else-if="entretiens.length === 0" class="vide">Aucun entretien planifié sur cette période.</p>

    <ul v-else class="liste">
      <li v-for="e in entretiens" :key="e.id">
        <strong>{{ e.candidatNom }}</strong> — {{ e.offreTitre }}
        <span>{{ formater(e.debut) }} ({{ e.dureeMinutes }} min)</span>
        <span v-if="e.lieu">Lieu : {{ e.lieu }}</span>
        <span v-if="e.lienVisio">Visio : {{ e.lienVisio }}</span>
        <span class="badge">{{ libelleStatut[e.statut] }}</span>
        <button
          v-if="e.statut === 'PLANIFIE'"
          type="button"
          class="lien"
          @click="annuler(e.id)"
        >
          Annuler
        </button>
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
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
}
.badge {
  font-weight: 600;
  color: #0b5c63;
}
.vide {
  color: #64748b;
}
</style>