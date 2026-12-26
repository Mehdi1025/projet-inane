<script setup lang="ts">
import { mesTests } from '@/api/passage'
import type { PassageTest } from '@/types'
import { LIBELLES_STATUT_PASSAGE } from '@/utils/passages'
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'

const tests = ref<PassageTest[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')

onMounted(async () => {
  try {
    tests.value = await mesTests()
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
})

function peutPasser(p: PassageTest) {
  return p.statut === 'ENVOYE' || p.statut === 'EN_COURS'
}
</script>

<template>
  <section class="page">
    <h1>Mes tests</h1>
    <p class="intro">Tests envoyés par les recruteurs. Le chronomètre démarre à l’ouverture du test.</p>

    <p v-if="etat === 'chargement'">Chargement…</p>
    <p v-else-if="etat === 'erreur'">Liste indisponible.</p>
    <p v-else-if="tests.length === 0" class="vide">Aucun test pour le moment.</p>

    <ul v-else class="liste">
      <li v-for="t in tests" :key="t.id">
        <div>
          <strong>{{ t.testTitre }}</strong>
          <span>{{ t.offreTitre }}</span>
          <span>{{ LIBELLES_STATUT_PASSAGE[t.statut] }} · limite {{ new Date(t.dateLimite).toLocaleString('fr-FR') }}</span>
        </div>
        <RouterLink
          v-if="peutPasser(t)"
          :to="{ name: 'passer-test', params: { id: t.id } }"
          class="btn-passer"
        >
          {{ t.statut === 'EN_COURS' ? 'Reprendre' : 'Commencer' }}
        </RouterLink>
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
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 14px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  background: #fff;
}
.liste li div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.btn-passer {
  font-weight: 600;
  white-space: nowrap;
}
.vide {
  color: #64748b;
}
</style>