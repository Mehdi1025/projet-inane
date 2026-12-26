<script setup lang="ts">
import { obtenirEvolution, obtenirTableauDeBord } from '@/api/statistique'
import type { PointEvolution, StatutCandidature, StatutOffre, TableauDeBord } from '@/types'
import { LIBELLES_STATUT_CANDIDATURE } from '@/utils/candidatures'
import { LIBELLES_STATUT_OFFRE } from '@/utils/offres'

function libelleOffre(st: string) {
  return LIBELLES_STATUT_OFFRE[st as StatutOffre] ?? st
}
function libelleCand(st: string) {
  return LIBELLES_STATUT_CANDIDATURE[st as StatutCandidature] ?? st
}
import { onMounted, ref } from 'vue'

const stats = ref<TableauDeBord | null>(null)
const evolution = ref<PointEvolution[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')

onMounted(async () => {
  try {
    const [tb, evo] = await Promise.all([obtenirTableauDeBord(), obtenirEvolution(6)])
    stats.value = tb
    evolution.value = evo
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
})

function pct(v: number) {
  return `${v.toFixed(1)} %`
}
</script>

<template>
  <section class="page">
    <h1>Tableau de bord</h1>

    <p v-if="etat === 'chargement'">Chargement…</p>
    <p v-else-if="etat === 'erreur'">Statistiques indisponibles (droits RH/recruteur ou backend arrêté).</p>

    <template v-else-if="stats">
      <div class="cartes">
        <article class="carte">
          <h2>Offres</h2>
          <p class="chiffre">{{ stats.offres.total }}</p>
          <ul>
            <li v-for="(nb, st) in stats.offres.parStatut" :key="st">
              {{ libelleOffre(st) }} : {{ nb }}
            </li>
          </ul>
        </article>
        <article class="carte">
          <h2>Candidatures</h2>
          <p class="chiffre">{{ stats.candidatures.total }}</p>
          <p>Conversion : {{ pct(stats.candidatures.tauxConversion) }}</p>
          <p>Rejet : {{ pct(stats.candidatures.tauxRejet) }}</p>
        </article>
        <article class="carte">
          <h2>Onboarding</h2>
          <p>{{ stats.onboarding.enCours }} en cours</p>
          <p>{{ stats.onboarding.termines }} terminés</p>
          <p>Progression moy. : {{ pct(stats.onboarding.progressionMoyenne) }}</p>
        </article>
      </div>

      <h2>Par statut candidature</h2>
      <ul class="tags">
        <li v-for="(nb, st) in stats.candidatures.parStatut" :key="st">
          {{ libelleCand(st) }} : <strong>{{ nb }}</strong>
        </li>
      </ul>

      <h2>Offres avec candidatures</h2>
      <table v-if="stats.parOffre.length > 0">
        <thead>
          <tr>
            <th>Offre</th>
            <th>Statut</th>
            <th>Candidatures</th>
            <th>Acceptées</th>
            <th>Conversion</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="ligne in stats.parOffre" :key="ligne.offreId">
            <td>{{ ligne.titre }}</td>
            <td>{{ libelleOffre(ligne.statut) }}</td>
            <td>{{ ligne.candidatures }}</td>
            <td>{{ ligne.acceptees }}</td>
            <td>{{ pct(ligne.tauxConversion) }}</td>
          </tr>
        </tbody>
      </table>
      <p v-else class="vide">Pas encore de candidature enregistrée.</p>

      <h2>Évolution (6 mois)</h2>
      <ul class="evo">
        <li v-for="pt in evolution" :key="pt.mois">{{ pt.mois }} : {{ pt.candidatures }} dépôt(s)</li>
      </ul>
    </template>
  </section>
</template>

<style scoped>
.cartes {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 16px;
  margin-bottom: 24px;
}
.carte {
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 16px;
}
.chiffre {
  font-size: 2rem;
  font-weight: 700;
  margin: 8px 0;
}
.tags {
  list-style: none;
  padding: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.tags li {
  background: #f1f5f9;
  padding: 8px 12px;
  border-radius: 8px;
}
table {
  width: 100%;
  border-collapse: collapse;
  background: #fff;
}
th,
td {
  border: 1px solid #e2e8f0;
  padding: 10px;
  text-align: left;
}
.evo {
  list-style: none;
  padding: 0;
}
.vide {
  color: #64748b;
}
</style>