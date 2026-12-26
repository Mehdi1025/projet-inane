<script setup lang="ts">
import { demarrerTest, soumettreTest } from '@/api/passage'
import type { CopieCandidat, TypeQuestion } from '@/types'
import axios from 'axios'
import Button from 'primevue/button'
import Message from 'primevue/message'
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

const props = defineProps<{ id: string }>()

const router = useRouter()
const copie = ref<CopieCandidat | null>(null)
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')
const erreur = ref<string | null>(null)
const envoi = ref(false)

const qcm = ref<Record<string, string[]>>({})
const personnalite = ref<Record<string, string>>({})
const ouverte = ref<Record<string, string>>({})

onMounted(async () => {
  try {
    copie.value = await demarrerTest(props.id)
    etat.value = 'pret'
  } catch (e) {
    etat.value = 'erreur'
    if (axios.isAxiosError(e) && e.response?.data?.message) {
      erreur.value = e.response.data.message as string
    }
  }
})

const finPrevue = computed(() =>
  copie.value ? new Date(copie.value.finPrevue).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' }) : '',
)

function basculerQcm(questionId: string, choixId: string, coche: boolean) {
  const actuel = new Set(qcm.value[questionId] ?? [])
  if (coche) actuel.add(choixId)
  else actuel.delete(choixId)
  qcm.value[questionId] = [...actuel]
}

function reponsesSoumission() {
  if (!copie.value) return []
  return copie.value.questions.map((q) => {
    if (q.type === 'OUVERTE') {
      return { questionId: q.id, texte: ouverte.value[q.id]?.trim() || undefined }
    }
  if (q.type === 'PERSONNALITE') {
      const cid = personnalite.value[q.id]
      return { questionId: q.id, choixIds: cid ? [cid] : undefined }
    }
    const ids = qcm.value[q.id]
    return { questionId: q.id, choixIds: ids?.length ? ids : undefined }
  }).filter((r) => r.choixIds?.length || r.texte)
}

async function rendre() {
  envoi.value = true
  erreur.value = null
  try {
    await soumettreTest(props.id, reponsesSoumission())
    await router.push({ name: 'mes-tests' })
  } catch (e) {
    if (axios.isAxiosError(e) && e.response?.data?.message) {
      erreur.value = e.response.data.message as string
    } else {
      erreur.value = 'Soumission impossible.'
    }
  } finally {
    envoi.value = false
  }
}

const libelleType = (t: TypeQuestion) =>
  t === 'QCM' ? 'QCM' : t === 'OUVERTE' ? 'Réponse libre' : 'Question comportementale'
</script>

<template>
  <section class="page">
    <p v-if="etat === 'chargement'">Préparation du test…</p>
    <p v-else-if="etat === 'erreur'">{{ erreur ?? 'Test indisponible.' }}</p>

    <template v-else-if="copie">
      <header class="entete">
        <h1>{{ copie.titre }}</h1>
        <p>{{ copie.description }}</p>
        <p class="chrono">À rendre avant {{ finPrevue }} ({{ copie.dureeMinutes }} min)</p>
      </header>

      <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>

      <form class="questions" @submit.prevent="rendre">
        <fieldset v-for="q in copie.questions" :key="q.id" class="question">
          <legend>
            <span class="type">{{ libelleType(q.type) }}</span>
            {{ q.enonce }}
            <span class="pts">({{ q.points }} pt{{ q.points > 1 ? 's' : '' }})</span>
          </legend>

          <template v-if="q.type === 'QCM'">
            <label v-for="c in q.choix" :key="c.id" class="choix">
              <input
                type="checkbox"
                :checked="qcm[q.id]?.includes(c.id)"
                @change="(ev) => basculerQcm(q.id, c.id, (ev.target as HTMLInputElement).checked)"
              />
              {{ c.libelle }}
            </label>
          </template>

          <template v-else-if="q.type === 'PERSONNALITE'">
            <label v-for="c in q.choix" :key="c.id" class="choix">
              <input v-model="personnalite[q.id]" type="radio" :name="q.id" :value="c.id" />
              {{ c.libelle }}
            </label>
          </template>

          <template v-else>
            <textarea v-model="ouverte[q.id]" rows="4" placeholder="Votre réponse…" />
          </template>
        </fieldset>

        <Button type="submit" label="Rendre le test" :loading="envoi" />
      </form>
    </template>
  </section>
</template>

<style scoped>
.entete .chrono {
  font-weight: 600;
  color: #b45309;
}
.questions {
  display: flex;
  flex-direction: column;
  gap: 20px;
}
.question {
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  padding: 16px;
  background: #fff;
}
legend {
  font-weight: 600;
  margin-bottom: 12px;
}
.type {
  display: inline-block;
  font-size: 12px;
  background: #e0f2f1;
  color: #0b5c63;
  padding: 2px 8px;
  border-radius: 6px;
  margin-right: 8px;
}
.pts {
  font-weight: 400;
  color: #64748b;
}
.choix {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  margin-bottom: 8px;
}
textarea {
  width: 100%;
  font: inherit;
  padding: 10px;
  border-radius: 8px;
  border: 1px solid #cbd5e1;
}
</style>