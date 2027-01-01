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
      erreur.value = 'La banque contient moins de 3 questions QCM : ajoutez-en avant de créer un test.'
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
      erreur.value = 'Le test n’a pas pu être créé.'
    }
  } finally {
    creation.value = false
  }
}
</script>

<template>
  <section class="page">
    <div class="tete-page">
      <div>
        <h1>Tests d’évaluation</h1>
        <p>Composez un test à partir de la banque de questions, puis envoyez-le depuis une candidature en cours d’examen ou en entretien.</p>
      </div>
      <div class="actions">
        <Button label="Test QCM (5 questions)" icon="pi pi-plus" :loading="creation" @click="creerTestDemo(false)" />
        <Button label="Test mixte (4 QCM + 1 ouverte)" icon="pi pi-plus" severity="secondary" outlined :loading="creation" @click="creerTestDemo(true)" />
      </div>
    </div>

    <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>
    <Message v-if="message" severity="success" :closable="false">{{ message }}</Message>

    <p v-if="etat === 'chargement'" role="status">Chargement des tests…</p>
    <p v-else-if="etat === 'erreur'" class="etat-vide" role="alert">
      <strong>Les tests n’ont pas pu être chargés.</strong>
      <button type="button" class="lien" @click="charger">Réessayer</button>
    </p>
    <div v-else-if="tests.length === 0" class="etat-vide">
      <strong>Aucun test pour l’instant.</strong>
      <p>Créez votre premier test avec l’un des boutons ci-dessus : les questions sont prises dans la banque.</p>
    </div>

    <ul v-else class="grille">
      <li v-for="t in tests" :key="t.id" class="surface test">
        <span class="icone" aria-hidden="true"><i class="pi pi-list-check" /></span>
        <h2>{{ t.titre }}</h2>
        <p class="description">{{ t.description }}</p>
        <dl class="chiffres">
          <div><dt>Questions</dt><dd>{{ t.nombreQuestions }}</dd></div>
          <div><dt>Durée</dt><dd>{{ t.dureeMinutes }} min</dd></div>
          <div><dt>Points</dt><dd>{{ t.pointsTotal }}</dd></div>
        </dl>
        <p class="auteur">Créé par {{ t.auteurNom }}</p>
      </li>
    </ul>
  </section>
</template>

<style scoped>
.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.grille {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(100%, 320px), 1fr));
  gap: 20px;
}
.test {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.icone {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  background: #ddf0e3;
  color: #1e6b42;
  margin-bottom: 4px;
}
.test h2 {
  margin: 0 !important;
  font-size: 19px;
}
.description {
  margin: 0;
  color: var(--p-texte-doux);
}
.chiffres {
  display: flex;
  gap: 28px;
  margin: 8px 0 0;
  padding-top: 14px;
  border-top: 1px solid var(--p-trait);
}
.chiffres dt {
  font-size: 14px;
  color: var(--p-texte-doux);
}
.chiffres dd {
  margin: 0;
  font: 650 20px var(--p-police-titre);
  font-variant-numeric: tabular-nums;
}
.auteur {
  margin: auto 0 0;
  padding-top: 6px;
  font-size: 14px;
  color: var(--p-texte-doux);
}
</style>
