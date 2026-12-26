<script setup lang="ts">
import { listerQuestions } from '@/api/question'
import { creerTest, listerTests } from '@/api/test'
import type { TestEvaluation } from '@/types'
import axios from 'axios'
import Button from 'primevue/button'
import Message from 'primevue/message'
import { onMounted, ref } from 'vue'

const tests = ref<TestEvaluation[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')
const message = ref<string | null>(null)
const erreur = ref<string | null>(null)
const creation = ref(false)

async function charger() {
  etat.value = 'chargement'
  try {
    tests.value = await listerTests()
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
}

onMounted(() => void charger())

async function creerTestDemo(mixte = false) {
  creation.value = true
  message.value = null
  erreur.value = null
  try {
    const qcm = await listerQuestions('QCM')
    if (qcm.length < 3) {
      erreur.value = 'Il faut au moins 3 questions QCM (import AM7 en dev).'
      return
    }
    const ids = qcm.slice(0, mixte ? 4 : 5).map((q) => q.id)
    if (mixte) {
      const toutes = await listerQuestions()
      const ouverte = toutes.find((q) => q.type === 'OUVERTE')
      if (ouverte) ids.push(ouverte.id)
    }
    await creerTest({
      titre: mixte ? 'Test mixte (QCM + ouverte)' : 'Test technique Passerelle',
      description: mixte
        ? 'QCM corrigés automatiquement + une question à noter manuellement.'
        : 'Sélection de questions QCM de la banque.',
      dureeMinutes: 30,
      questionIds: ids,
    })
    message.value = 'Test créé. Vous pouvez l’envoyer depuis Candidatures.'
    await charger()
  } catch (e) {
    if (axios.isAxiosError(e) && e.response?.data?.message) {
      erreur.value = e.response.data.message as string
    } else {
      erreur.value = 'Création impossible.'
    }
  } finally {
    creation.value = false
  }
}
</script>

<template>
  <section class="page">
    <h1>Tests d'évaluation</h1>
    <p class="intro">
      Composez des tests puis envoyez-les aux candidats (statut EN_COURS ou ENTRETIEN) depuis l’onglet Candidatures.
    </p>

    <div class="barre">
      <Button label="Créer un test démo (5 QCM)" :loading="creation" @click="creerTestDemo(false)" />
      <Button
        label="Test mixte (4 QCM + 1 ouverte)"
        severity="secondary"
        :loading="creation"
        @click="creerTestDemo(true)"
      />
    </div>

    <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>
    <Message v-if="message" severity="success" :closable="false">{{ message }}</Message>

    <p v-if="etat === 'chargement'">Chargement…</p>
    <p v-else-if="etat === 'erreur'">Liste des tests indisponible.</p>
    <p v-else-if="tests.length === 0" class="vide">Aucun test. Créez un test démo ci-dessus.</p>

    <ul v-else class="liste">
      <li v-for="t in tests" :key="t.id">
        <strong>{{ t.titre }}</strong>
        <span>{{ t.description }}</span>
        <span>{{ t.nombreQuestions }} question(s) · {{ t.dureeMinutes }} min · {{ t.pointsTotal }} pts</span>
        <span class="auteur">Par {{ t.auteurNom }}</span>
      </li>
    </ul>
  </section>
</template>

<style scoped>
.intro {
  color: #64748b;
  margin-top: 0;
  max-width: 58ch;
}
.barre {
  margin-bottom: 16px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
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
.auteur {
  font-size: 0.9rem;
  color: #64748b;
}
.vide {
  color: #64748b;
}
</style>