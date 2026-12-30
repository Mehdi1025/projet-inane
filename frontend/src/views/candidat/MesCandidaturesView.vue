<script setup lang="ts">
import { mesCandidatures } from '@/api/candidature'
import type { Candidature } from '@/types'
import { depuis } from '@/utils/dates'
import { LIBELLES_STATUT_CANDIDATURE } from '@/utils/candidatures'
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'

const candidatures = ref<Candidature[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')

async function charger() {
  etat.value = 'chargement'
  try {
    candidatures.value = await mesCandidatures()
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
}

onMounted(() => void charger())

const lignes = computed(() =>
  candidatures.value.map((c) => ({
    id: c.id,
    titre: c.offreTitre,
    statut: LIBELLES_STATUT_CANDIDATURE[c.statut],
    date: depuis(c.createdAt),
    lienDetail: { name: 'detail-candidature', params: { id: c.id } },
  })),
)

const chargement = computed(() => etat.value === 'chargement')
const vide = computed(() => etat.value === 'pret' && lignes.value.length === 0)

</script>

<template>
  <section class="page">
    <h1>Mes candidatures</h1>
    <p class="intro">Suivez l’avancement de chaque dossier déposé sur Passerelle.</p>

    <p v-if="chargement" role="status">Chargement…</p>

    <p v-else-if="etat === 'erreur'" class="message">
      Impossible de charger vos candidatures.
      <button type="button" class="lien" @click="charger">Réessayer</button>
    </p>

    <p v-else-if="vide" class="message">
      Vous n’avez pas encore postulé.
      <RouterLink :to="{ name: 'offres' }">Parcourir les offres</RouterLink>
    </p>

    <ul v-else class="liste">
      <li v-for="ligne in lignes" :key="ligne.id">
        <div class="infos">
          <RouterLink :to="ligne.lienDetail" class="titre">{{ ligne.titre }}</RouterLink>
          <span class="statut">{{ ligne.statut }}</span>
          <span class="date">Déposée {{ ligne.date }}</span>
        </div>
        <RouterLink :to="ligne.lienDetail" class="lien">Voir le détail</RouterLink>
      </li>
    </ul>
  </section>
</template>

<style scoped>
.intro {
  color: #64748b;
  margin-top: 0;
}
.message {
  padding: 16px;
  background: #f1f5f9;
  border-radius: 8px;
}
.liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.liste li {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 16px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  background: #fff;
}
.infos {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.titre {
  font-weight: 700;
  color: #0b5c63;
}
.statut {
  font-weight: 600;
}
.date {
  font-size: 0.9rem;
  color: #64748b;
}
</style>