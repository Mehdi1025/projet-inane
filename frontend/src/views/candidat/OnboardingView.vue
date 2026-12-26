<script setup lang="ts">
import { deposerDocumentOnboarding, mesDossiersOnboarding } from '@/api/onboarding'
import type { DossierOnboarding, DocumentOnboarding } from '@/types'
import Message from 'primevue/message'
import { computed, onMounted, ref } from 'vue'

const dossiers = ref<DossierOnboarding[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')
const message = ref<string | null>(null)
const erreur = ref<string | null>(null)
const uploadId = ref<string | null>(null)

const dossier = computed(() => dossiers.value[0] ?? null)

onMounted(async () => {
  try {
    dossiers.value = await mesDossiersOnboarding()
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
})

const libelleDoc: Record<DocumentOnboarding['statut'], string> = {
  ATTENDU: 'À fournir',
  DEPOSE: 'Déposé',
  VALIDE: 'Validé',
  REFUSE: 'Refusé',
}

async function deposer(doc: DocumentOnboarding, event: Event) {
  const input = event.target as HTMLInputElement
  const fichier = input.files?.[0]
  if (!fichier) return
  uploadId.value = doc.id
  erreur.value = null
  message.value = null
  try {
    await deposerDocumentOnboarding(doc.id, fichier)
    dossiers.value = await mesDossiersOnboarding()
    message.value = 'Document envoyé.'
  } catch {
    erreur.value = 'Envoi refusé (PDF, 5 Mo max.).'
  } finally {
    uploadId.value = null
    input.value = ''
  }
}
</script>

<template>
  <section class="page">
    <h1>Mon onboarding</h1>

    <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>
    <Message v-if="message" severity="success" :closable="false">{{ message }}</Message>

    <p v-if="etat === 'chargement'">Chargement…</p>
    <p v-else-if="etat === 'erreur'">Dossier indisponible.</p>
    <p v-else-if="!dossier" class="vide">
      Aucun onboarding actif. Il sera ouvert lorsque votre candidature sera acceptée.
    </p>

    <template v-else>
      <p class="intro">
        {{ dossier.poste }} — progression <strong>{{ dossier.progression }} %</strong>
        <span v-if="dossier.mentorNom"> · Mentor : {{ dossier.mentorNom }}</span>
      </p>

      <h2>Étapes</h2>
      <ol class="etapes">
        <li v-for="e in dossier.etapes" :key="e.id" :class="{ fait: e.terminee }">
          <strong>{{ e.libelle }}</strong>
          <span>{{ e.description }}</span>
        </li>
      </ol>

      <h2>Documents</h2>
      <ul class="docs">
        <li v-for="doc in dossier.documents" :key="doc.id">
          <div>
            <strong>{{ doc.libelle }}</strong>
            <span class="statut">{{ libelleDoc[doc.statut] }}</span>
            <p v-if="doc.commentaireRh" class="commentaire">{{ doc.commentaireRh }}</p>
            <label v-if="doc.statut === 'ATTENDU' || doc.statut === 'REFUSE'">
              <span class="visuellement-cache">Fichier PDF pour {{ doc.libelle }}</span>
              <input
                type="file"
                accept="application/pdf,.pdf"
                :disabled="uploadId === doc.id"
                @change="(ev) => deposer(doc, ev)"
              />
            </label>
          </div>
        </li>
      </ul>
    </template>
  </section>
</template>

<style scoped>
.intro {
  color: #64748b;
}
.etapes {
  padding-left: 1.25rem;
}
.etapes li {
  margin-bottom: 12px;
  opacity: 0.85;
}
.etapes li.fait {
  opacity: 1;
}
.etapes li.fait strong::before {
  content: '✓ ';
  color: #0b5c63;
}
.docs {
  list-style: none;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.docs li {
  padding: 12px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #fff;
}
.statut {
  font-weight: 600;
  margin-left: 8px;
}
.commentaire {
  color: #b45309;
  font-size: 0.9rem;
}
.vide {
  color: #64748b;
}
.visuellement-cache {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
}
</style>