<script setup lang="ts">
import { planifierEntretien } from '@/api/entretien'
import type { Candidature } from '@/types'
import { dateHeureLocaleDefaut, dateHeureLocaleVersApi } from '@/utils/dates'
import axios from 'axios'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import { ref, watch } from 'vue'

const props = defineProps<{ candidature: Candidature | null; visible: boolean }>()
const emit = defineEmits<{ 'update:visible': [boolean]; planifie: [] }>()

const debut = ref(dateHeureLocaleDefaut(3))
const duree = ref(45)
const lieu = ref('')
const lienVisio = ref('')
const chargement = ref(false)
const erreur = ref<string | null>(null)

watch(
  () => props.visible,
  (ouvert) => {
    if (ouvert) {
      debut.value = dateHeureLocaleDefaut(3)
      erreur.value = null
    }
  },
)

async function soumettre() {
  if (!props.candidature) return
  chargement.value = true
  erreur.value = null
  try {
    await planifierEntretien({
      candidatureId: props.candidature.id,
      debut: dateHeureLocaleVersApi(debut.value),
      dureeMinutes: duree.value,
      lieu: lieu.value.trim() || undefined,
      lienVisio: lienVisio.value.trim() || undefined,
    })
    emit('planifie')
    emit('update:visible', false)
  } catch (e) {
    if (axios.isAxiosError(e) && e.response?.data?.message) {
      erreur.value = e.response.data.message as string
    } else {
      erreur.value = 'Planification impossible.'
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
    header="Planifier un entretien"
    :style="{ width: 'min(420px, 95vw)' }"
    @update:visible="emit('update:visible', $event)"
  >
    <p v-if="candidature">
      Candidat : <strong>{{ candidature.candidatNom }}</strong>
    </p>
    <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>
    <form class="formulaire" @submit.prevent="soumettre">
      <label>
        Début
        <input v-model="debut" type="datetime-local" required class="champ" />
      </label>
      <label>
        Durée (minutes)
        <input v-model.number="duree" type="number" min="15" max="480" required class="champ" />
      </label>
      <label>
        Lieu (optionnel)
        <InputText v-model="lieu" placeholder="Bureau Paris, sur site…" />
      </label>
      <label>
        Lien visio (optionnel)
        <InputText v-model="lienVisio" placeholder="https://…" />
      </label>
      <p class="aide">Candidature en EN_COURS ou ENTRETIEN uniquement.</p>
      <Button type="submit" label="Planifier" :loading="chargement" />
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