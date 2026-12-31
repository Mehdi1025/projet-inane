<script setup lang="ts">
import { corrigerPassage, obtenirCopiePassage } from '@/api/passage'
import type { CopieCorrigee } from '@/types'
import { LIBELLES_STATUT_PASSAGE } from '@/utils/passages'
import axios from 'axios'
import Button from 'primevue/button'
import Message from 'primevue/message'
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'

const props = defineProps<{ id: string }>()

const copie = ref<CopieCorrigee | null>(null)
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')
const erreur = ref<string | null>(null)
const succes = ref<string | null>(null)
const envoi = ref(false)

/** Notes saisies pour chaque question ouverte (questionId → points). */
const notes = ref<Record<string, number>>({})

const questionsOuvertes = computed(() => copie.value?.questions.filter((q) => q.type === 'OUVERTE') ?? [])

const peutCorriger = computed(
  () => copie.value?.passage.statut === 'TERMINE' && questionsOuvertes.value.length > 0,
)

function initialiserNotes(data: CopieCorrigee) {
  const map: Record<string, number> = {}
  for (const q of data.questions) {
    if (q.type === 'OUVERTE') {
      map[q.questionId] = q.pointsObtenus ?? 0
    }
  }
  notes.value = map
}

onMounted(async () => {
  try {
    const data = await obtenirCopiePassage(props.id)
    copie.value = data
    initialiserNotes(data)
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
})

function scoreAffiche(valeur: number | string | null | undefined) {
  if (valeur == null) return '—'
  return typeof valeur === 'number' ? String(valeur) : valeur
}

async function enregistrer() {
  if (!copie.value) return
  envoi.value = true
  erreur.value = null
  succes.value = null
  const payload = questionsOuvertes.value.map((q) => ({
    questionId: q.questionId,
    points: Math.min(q.points, Math.max(0, notes.value[q.questionId] ?? 0)),
  }))
  try {
    const data = await corrigerPassage(props.id, payload)
    copie.value = data
    initialiserNotes(data)
    succes.value = data.correctionManuelleTerminee
      ? `Score final : ${scoreAffiche(data.passage.scoreTotal)} / 100`
      : 'Notes enregistrées.'
  } catch (e) {
    if (axios.isAxiosError(e) && e.response?.data?.message) {
      erreur.value = e.response.data.message as string
    } else {
      erreur.value = 'Enregistrement impossible.'
    }
  } finally {
    envoi.value = false
  }
}
</script>

<template>
  <section class="page">
    <p class="fil">
      <RouterLink :to="{ name: 'candidatures-recruteur' }">Candidatures</RouterLink>
      <span aria-hidden="true">/</span>
      <span>Correction du test</span>
    </p>

    <p v-if="etat === 'chargement'">Chargement de la copie…</p>
    <p v-else-if="etat === 'erreur'">Copie indisponible ou accès refusé.</p>

    <template v-else-if="copie">
      <header class="entete">
        <h1>{{ copie.passage.testTitre }}</h1>
        <p>
          {{ copie.passage.candidatNom }} — {{ copie.passage.offreTitre }}
        </p>
        <p class="meta">
          Statut : {{ LIBELLES_STATUT_PASSAGE[copie.passage.statut] }}
          · QCM : {{ scoreAffiche(copie.passage.scoreAuto) }} / {{ copie.pointsMaxAuto }} pts
          <span v-if="copie.pointsMaxManuel > 0">
            · Ouvertes : {{ scoreAffiche(copie.passage.scoreManuel) }} / {{ copie.pointsMaxManuel }} pts
          </span>
          · Total :
          <strong>{{ scoreAffiche(copie.passage.scoreTotal) }}</strong>
          <span v-if="copie.passage.scoreTotal != null">/ 100</span>
        </p>
        <p v-if="copie.pointsMaxManuel > 0 && !copie.correctionManuelleTerminee" class="alerte">
          Questions ouvertes en attente de notation.
        </p>
      </header>

      <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>
      <Message v-if="succes" severity="success" :closable="false">{{ succes }}</Message>

      <div class="questions">
        <article v-for="q in copie.questions" :key="q.questionId" class="carte" :class="q.type.toLowerCase()">
          <h2>
            <span class="ordre">Q{{ q.ordre }}</span>
            {{ q.enonce }}
            <span class="pts">({{ q.points }} pt{{ q.points > 1 ? 's' : '' }})</span>
          </h2>

          <template v-if="q.type === 'QCM'">
            <ul class="choix">
              <li v-for="c in q.choix" :key="c.id" :class="{ bon: c.correct, choix: c.coche }">
                <span v-if="c.coche" aria-label="coché">☑</span>
                <span v-else>☐</span>
                {{ c.libelle }}
                <span v-if="c.correct" class="tag">Bonne réponse</span>
              </li>
            </ul>
            <p v-if="q.pointsObtenus != null" class="note-auto">Points QCM (auto) : {{ q.pointsObtenus }}</p>
          </template>

          <template v-else-if="q.type === 'OUVERTE'">
            <blockquote class="reponse">
              {{ q.texteCandidat?.trim() || '(Aucune réponse)' }}
            </blockquote>
            <label v-if="peutCorriger" class="note">
              Points attribués (0 – {{ q.points }})
              <input
                v-model.number="notes[q.questionId]"
                type="number"
                :min="0"
                :max="q.points"
                class="champ"
              />
            </label>
            <p v-else-if="q.pointsObtenus != null">Noté : {{ q.pointsObtenus }} / {{ q.points }}</p>
          </template>

          <template v-else>
            <ul class="choix">
              <li v-for="c in q.choix" :key="c.id" :class="{ choix: c.coche }">
                {{ c.coche ? '●' : '○' }} {{ c.libelle }}
              </li>
            </ul>
            <p class="aide">Question personnalité — non notée automatiquement.</p>
          </template>
        </article>
      </div>

      <div v-if="peutCorriger" class="pied">
        <Button label="Enregistrer les notes" :loading="envoi" @click="enregistrer" />
      </div>
    </template>
  </section>
</template>

<style scoped>
.fil {
  margin: 0 0 16px;
  color: #4a6166;
  display: flex;
  gap: 8px;
}
.entete h1 {
  margin: 0 0 8px;
}
.meta {
  color: #4a6166;
  font-size: 0.95rem;
}
.alerte {
  color: #7a4a05;
  font-weight: 600;
}
.questions {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-top: 20px;
}
.carte {
  background: #fff;
  border: 1px solid var(--p-trait-leger);
  border-radius: var(--p-rayon-surface);
  box-shadow: var(--p-ombre);
  padding: 16px;
}
.carte h2 {
  font-size: 1.05rem;
  margin: 0 0 12px;
}
.ordre {
  color: #0b5c63;
  margin-right: 8px;
}
.pts {
  font-weight: 400;
  color: #4a6166;
  font-size: 0.9rem;
}
.choix {
  list-style: none;
  padding: 0;
  margin: 0;
}
.choix li {
  padding: 6px 0;
}
.choix li.bon {
  font-weight: 600;
}
.choix li.choix {
  background: #eef7f6;
  padding-left: 8px;
  border-radius: 6px;
}
.tag {
  font-size: 12px;
  color: #047857;
  margin-left: 8px;
}
.reponse {
  margin: 0 0 12px;
  padding: 12px;
  background: #f2f6f5;
  border-left: 3px solid #0b5c63;
  white-space: pre-wrap;
}
.note {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-weight: 600;
  max-width: 200px;
}
.champ {
  font: inherit;
  padding: 8px;
  border: 1px solid #c9dedd;
  border-radius: 8px;
}
.note-auto,
.aide {
  font-size: 0.9rem;
  color: #4a6166;
  margin: 8px 0 0;
}
.pied {
  margin-top: 24px;
}
</style>