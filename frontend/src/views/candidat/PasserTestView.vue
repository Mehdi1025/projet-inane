<script setup lang="ts">
import { demarrerTest, soumettreTest } from '@/api/passage'
import type { CopieCandidat, TypeQuestion } from '@/types'
import axios from 'axios'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Dialog from 'primevue/dialog'
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'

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

// Compte à rebours : mis à jour toutes les 15 s, assez pour un affichage à la minute.
const maintenant = ref(Date.now())
const minuteur = window.setInterval(() => (maintenant.value = Date.now()), 15_000)
onUnmounted(() => window.clearInterval(minuteur))
const minutesRestantes = computed(() => {
  if (!copie.value) return null
  const fin = new Date(copie.value.finPrevue).getTime()
  if (Number.isNaN(fin)) return null
  return Math.max(0, Math.ceil((fin - maintenant.value) / 60_000))
})
const texteChrono = computed(() => {
  const m = minutesRestantes.value
  if (m === null) return `Durée : ${copie.value?.dureeMinutes ?? ''} min`
  if (m === 0) return 'Temps écoulé : rendez le test maintenant'
  return `${m} min restante${m > 1 ? 's' : ''} · à rendre avant ${finPrevue.value}`
})
const tempsCourt = computed(() => minutesRestantes.value !== null && minutesRestantes.value <= 5)

const estRepondue = (id: string, type: TypeQuestion) =>
  type === 'OUVERTE' ? Boolean(ouverte.value[id]?.trim()) : type === 'PERSONNALITE' ? Boolean(personnalite.value[id]) : (qcm.value[id]?.length ?? 0) > 0
const repondues = computed(() => copie.value?.questions.filter((q) => estRepondue(q.id, q.type)).length ?? 0)
const total = computed(() => copie.value?.questions.length ?? 0)
const largeurProgression = computed(() => `${total.value ? Math.round((repondues.value * 100) / total.value) : 0}%`)
const sansReponse = computed(() => total.value - repondues.value)
const confirmation = ref(false)
const texteConfirmation = computed(() =>
  sansReponse.value === 0
    ? 'Vous avez répondu à toutes les questions. Une fois rendu, le test ne peut plus être modifié.'
    : `${sansReponse.value} question${sansReponse.value > 1 ? 's restent' : ' reste'} sans réponse. Une fois rendu, le test ne peut plus être modifié.`,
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
  confirmation.value = false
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
    <RouterLink :to="{ name: 'mes-tests' }" class="retour"><i class="pi pi-arrow-left" aria-hidden="true" /> Mes tests</RouterLink>
    <p v-if="etat === 'chargement'" role="status">Préparation du test…</p>
    <p v-else-if="etat === 'erreur'" class="etat-vide" role="alert">
      <strong>Ce test ne peut pas être ouvert.</strong>
      {{ erreur ?? 'Il a peut-être expiré ou déjà été rendu.' }}
    </p>

    <template v-else-if="copie">
      <header class="tete-page">
        <div>
          <h1>{{ copie.titre }}</h1>
          <p>{{ copie.description }}</p>
        </div>
      </header>

      <div class="barre-test" :class="{ urgent: tempsCourt }">
        <p class="chrono" role="timer" aria-live="off"><i class="pi pi-clock" aria-hidden="true" /> {{ texteChrono }}</p>
        <div class="progression">
          <span>{{ repondues }} / {{ total }} réponses</span>
          <span class="jauge" aria-hidden="true"><span :style="{ width: largeurProgression }" /></span>
        </div>
      </div>

      <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>

      <form class="questions" @submit.prevent="confirmation = true">
        <fieldset v-for="(q, index) in copie.questions" :key="q.id" class="surface question">
          <legend class="visuellement-cache">Question {{ index + 1 }} sur {{ total }}</legend>
          <p class="entete-q">
            <span class="numero">Question {{ index + 1 }}</span>
            <span class="type">{{ libelleType(q.type) }}</span>
            <span class="pts">{{ q.points }} point{{ q.points > 1 ? 's' : '' }}</span>
          </p>
          <p class="enonce">{{ q.enonce }}</p>

          <div v-if="q.type === 'QCM'" class="choix-liste">
            <p class="consigne">Plusieurs réponses possibles.</p>
            <label v-for="c in q.choix" :key="c.id" class="choix">
              <input
                type="checkbox"
                :checked="qcm[q.id]?.includes(c.id)"
                @change="(ev) => basculerQcm(q.id, c.id, (ev.target as HTMLInputElement).checked)"
              />
              <span>{{ c.libelle }}</span>
            </label>
          </div>

          <div v-else-if="q.type === 'PERSONNALITE'" class="choix-liste">
            <label v-for="c in q.choix" :key="c.id" class="choix">
              <input v-model="personnalite[q.id]" type="radio" :name="q.id" :value="c.id" />
              <span>{{ c.libelle }}</span>
            </label>
          </div>

          <template v-else>
            <label :for="`rep-${q.id}`" class="visuellement-cache">Votre réponse</label>
            <textarea :id="`rep-${q.id}`" v-model="ouverte[q.id]" rows="5" placeholder="Votre réponse…" />
          </template>
        </fieldset>

        <div class="pied-test">
          <p>{{ repondues }} question{{ repondues > 1 ? 's' : '' }} répondue{{ repondues > 1 ? 's' : '' }} sur {{ total }}.</p>
          <Button type="submit" label="Rendre le test" icon="pi pi-send" :loading="envoi" />
        </div>
      </form>

      <Dialog v-model:visible="confirmation" modal header="Rendre le test ?" :style="{ width: 'min(460px, 95vw)' }">
        <p class="texte-confirmation">{{ texteConfirmation }}</p>
        <template #footer>
          <Button label="Continuer le test" text severity="secondary" @click="confirmation = false" />
          <Button label="Rendre le test" @click="rendre" />
        </template>
      </Dialog>
    </template>
  </section>
</template>

<style scoped>
.retour {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 44px;
  margin-bottom: 8px;
  font-weight: 600;
}
.barre-test {
  position: sticky;
  top: 84px;
  z-index: 5;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px 24px;
  margin-bottom: 20px;
  padding: 14px 20px;
  border-radius: var(--p-rayon-surface);
  background: var(--p-nuit);
  color: #fff;
  box-shadow: var(--p-ombre);
}
.urgent {
  background: #744e00;
}
.chrono {
  margin: 0;
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 600;
}
.progression {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 15px;
  color: #d7e8e7;
}
.progression .jauge {
  width: 140px;
  height: 8px;
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.25);
  overflow: hidden;
}
.progression .jauge span {
  display: block;
  height: 100%;
  background: var(--p-or);
}
.questions {
  display: flex;
  flex-direction: column;
  gap: 20px;
}
.question {
  position: relative;
  margin: 0;
}
.entete-q {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 12px;
  margin: 0 0 10px;
}
.numero {
  font-weight: 650;
  color: var(--p-petrole);
}
.type {
  font-size: 13px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 6px;
  background: var(--p-teinte);
  color: var(--p-petrole-fonce);
}
.pts {
  margin-left: auto;
  font-size: 14px;
  color: var(--p-texte-doux);
}
.enonce {
  margin: 0 0 16px;
  font: 600 19px / 1.4 var(--p-police-titre);
}
.consigne {
  margin: 0 0 4px;
  font-size: 14px;
  color: var(--p-texte-doux);
}
.choix-liste {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.choix {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 48px;
  padding: 10px 14px;
  border: 1px solid var(--p-trait);
  border-radius: var(--p-rayon);
  cursor: pointer;
}
.choix:hover {
  border-color: var(--p-petrole);
}
.choix:has(input:checked) {
  border-color: var(--p-petrole);
  background: #eef7f6;
}
.choix input {
  width: 20px;
  height: 20px;
  flex-shrink: 0;
}
textarea {
  width: 100%;
  font: inherit;
  padding: 12px;
  border-radius: var(--p-rayon);
  border: 1px solid var(--p-champ);
  line-height: 1.55;
  resize: vertical;
}
.pied-test {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.pied-test p {
  margin: 0;
  color: var(--p-texte-doux);
}
.texte-confirmation {
  margin: 0;
  line-height: 1.55;
}
@media (max-width: 960px) {
  .barre-test {
    top: 72px;
  }
}
</style>
