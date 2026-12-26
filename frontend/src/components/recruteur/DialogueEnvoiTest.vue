<script setup lang="ts">
import { envoyerTest } from '@/api/passage'
import { listerTests } from '@/api/test'
import type { Candidature, TestEvaluation } from '@/types'
import { dateHeureLocaleDefaut, dateHeureLocaleVersApi } from '@/utils/dates'
import axios from 'axios'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import Message from 'primevue/message'
import Select from 'primevue/select'
import { onMounted, ref, watch } from 'vue'

const props = defineProps<{ candidature: Candidature | null; visible: boolean }>()
const emit = defineEmits<{ 'update:visible': [boolean]; envoye: [] }>()

const tests = ref<TestEvaluation[]>([])
const testId = ref<string | null>(null)
const dateLimite = ref(dateHeureLocaleDefaut(7))
const chargement = ref(false)
const erreur = ref<string | null>(null)

async function chargerTests() {
  try {
    tests.value = await listerTests()
    if (!testId.value && tests.value.length > 0) {
      testId.value = tests.value[0].id
    }
  } catch {
    tests.value = []
  }
}

onMounted(() => void chargerTests())

watch(
  () => props.visible,
  (ouvert) => {
    if (ouvert) {
      dateLimite.value = dateHeureLocaleDefaut(7)
      erreur.value = null
      void chargerTests()
    }
  },
)

const optionsTests = () =>
  tests.value.map((t) => ({
    label: `${t.titre} (${t.nombreQuestions} q., ${t.dureeMinutes} min)`,
    value: t.id,
  }))

async function soumettre() {
  if (!props.candidature || !testId.value) {
    erreur.value = 'Choisissez un test (créez-en un dans l’onglet Tests si la liste est vide).'
    return
  }
  chargement.value = true
  erreur.value = null
  try {
    await envoyerTest({
      testId: testId.value,
      candidatureId: props.candidature.id,
      dateLimite: dateHeureLocaleVersApi(dateLimite.value),
    })
    emit('envoye')
    emit('update:visible', false)
  } catch (e) {
    if (axios.isAxiosError(e) && e.response?.data?.message) {
      erreur.value = e.response.data.message as string
    } else {
      erreur.value = 'Envoi impossible.'
    }
  } finally {
    chargement.value = false
  }
}
</script>

<template>
  <Dialog
    :visible="visible"
    modal
    header="Envoyer un test"
    :style="{ width: 'min(440px, 95vw)' }"
    @update:visible="emit('update:visible', $event)"
  >
    <p v-if="candidature">
      Candidat : <strong>{{ candidature.candidatNom }}</strong>
    </p>
    <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>
    <form class="formulaire" @submit.prevent="soumettre">
      <label>
        Test
        <Select
          v-model="testId"
          :options="optionsTests()"
          option-label="label"
          option-value="value"
          placeholder="Aucun test disponible"
        />
      </label>
      <label>
        Date limite
        <input v-model="dateLimite" type="datetime-local" required class="champ" />
      </label>
      <p class="aide">Candidature EN_COURS ou ENTRETIEN · limite ≥ 1 h dans le futur.</p>
      <Button type="submit" label="Envoyer" :loading="chargement" :disabled="tests.length === 0" />
    </form>
  </Dialog>
</template>

<style scoped>
.formulaire {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
label {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-weight: 600;
  font-size: 14px;
}
.champ {
  font: inherit;
  padding: 8px 10px;
  border-radius: 8px;
  border: 1px solid #cbd5e1;
}
.aide {
  margin: 0;
  font-size: 13px;
  color: #64748b;
}
</style>