<script setup lang="ts">
import {
  cvCandidature,
  lettrePdfCandidature,
  obtenirCandidature,
  retirerCandidature,
} from '@/api/candidature'
import { mesTests } from '@/api/passage'
import type { Candidature, PassageTest } from '@/types'
import { LIBELLES_STATUT_CANDIDATURE } from '@/utils/candidatures'
import { depuis } from '@/utils/dates'
import { LIBELLES_STATUT_PASSAGE } from '@/utils/passages'
import axios from 'axios'
import Message from 'primevue/message'
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'

const props = defineProps<{ id: string }>()

const candidature = ref<Candidature | null>(null)
const passages = ref<PassageTest[]>([])
const etat = ref<'chargement' | 'pret' | 'introuvable' | 'erreur'>('chargement')
const erreur = ref<string | null>(null)
const actionCv = ref(false)
const actionLettre = ref(false)
const actionRetrait = ref(false)

const peutRetirer = computed(
  () => candidature.value?.statut === 'RECUE' || candidature.value?.statut === 'EN_COURS',
)

async function charger() {
  etat.value = 'chargement'
  erreur.value = null
  try {
    const [c, tests] = await Promise.all([obtenirCandidature(props.id), mesTests()])
    candidature.value = c
    passages.value = tests.filter((t) => t.candidatureId === props.id)
    etat.value = 'pret'
  } catch (e) {
    const code = axios.isAxiosError(e) ? e.response?.status : undefined
    etat.value = code === 404 || code === 403 ? 'introuvable' : 'erreur'
  }
}

onMounted(() => void charger())

async function ouvrirPdf(chargerBlob: () => Promise<Blob>, chargement: { value: boolean }) {
  erreur.value = null
  const fenetre = window.open('', '_blank')
  chargement.value = true
  try {
    const url = URL.createObjectURL(await chargerBlob())
    if (fenetre) fenetre.location.href = url
    else window.location.assign(url)
    setTimeout(() => URL.revokeObjectURL(url), 60_000)
  } catch (e) {
    fenetre?.close()
    if (axios.isAxiosError(e) && e.response?.data?.message) {
      erreur.value = e.response.data.message as string
    } else {
      erreur.value = 'Le document n’a pas pu être ouvert.'
    }
  } finally {
    chargement.value = false
  }
}

function ouvrirCv() {
  return ouvrirPdf(() => cvCandidature(props.id), actionCv)
}

function ouvrirLettre() {
  return ouvrirPdf(() => lettrePdfCandidature(props.id), actionLettre)
}

function peutPasser(p: PassageTest) {
  return p.statut === 'ENVOYE' || p.statut === 'EN_COURS'
}

async function retirer() {
  if (!candidature.value) return
  actionRetrait.value = true
  erreur.value = null
  try {
    candidature.value = await retirerCandidature(candidature.value.id)
  } catch (e) {
    if (axios.isAxiosError(e) && e.response?.data?.message) {
      erreur.value = e.response.data.message as string
    } else {
      erreur.value = 'Impossible de retirer cette candidature.'
    }
  } finally {
    actionRetrait.value = false
  }
}
</script>

<template>
  <section class="page">
    <RouterLink :to="{ name: 'mes-candidatures' }" class="retour">
      <i class="pi pi-arrow-left" aria-hidden="true" /> Mes candidatures
    </RouterLink>

    <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>

    <p v-if="etat === 'chargement'" role="status">Chargement…</p>
    <p v-else-if="etat === 'introuvable'">Cette candidature est introuvable ou ne vous appartient pas.</p>
    <p v-else-if="etat === 'erreur'">
      Impossible de charger le dossier.
      <button type="button" class="lien" @click="charger">Réessayer</button>
    </p>

    <template v-else-if="candidature">
      <header class="entete">
        <div>
          <h1>{{ candidature.offreTitre }}</h1>
          <p class="meta">
            <span class="statut">{{ LIBELLES_STATUT_CANDIDATURE[candidature.statut] }}</span>
            · Déposée {{ depuis(candidature.createdAt) }}
          </p>
          <RouterLink :to="{ name: 'offre-detail', params: { id: candidature.offreId } }" class="lien-offre">
            Voir l’offre
          </RouterLink>
        </div>
        <button
          v-if="peutRetirer"
          type="button"
          class="btn-retirer"
          :disabled="actionRetrait"
          @click="retirer"
        >
          Retirer ma candidature
        </button>
      </header>

      <section class="bloc" aria-labelledby="titre-dossier">
        <h2 id="titre-dossier">Mon dossier</h2>
        <div class="actions-pdf">
          <button type="button" class="btn-doc" :disabled="actionCv" @click="ouvrirCv">
            Voir mon CV
          </button>
          <button
            v-if="candidature.lettrePdf"
            type="button"
            class="btn-doc"
            :disabled="actionLettre"
            @click="ouvrirLettre"
          >
            Voir ma lettre (PDF)
          </button>
        </div>
        <div v-if="candidature.lettreTexte" class="lettre-texte">
          <h3>Lettre de motivation</h3>
          <p>{{ candidature.lettreTexte }}</p>
        </div>
        <p class="consentement">
          Consentement RGPD enregistré le
          {{ new Date(candidature.consentementLe).toLocaleDateString('fr-FR', { dateStyle: 'long' }) }}.
        </p>
      </section>

      <section class="bloc" aria-labelledby="titre-tests">
        <h2 id="titre-tests">Tests associés</h2>
        <p v-if="passages.length === 0" class="vide">Aucun test envoyé pour cette candidature pour le moment.</p>
        <ul v-else class="liste-tests">
          <li v-for="t in passages" :key="t.id">
            <div>
              <strong>{{ t.testTitre }}</strong>
              <span>{{ LIBELLES_STATUT_PASSAGE[t.statut] }}</span>
              <span class="limite">À rendre avant le {{ new Date(t.dateLimite).toLocaleString('fr-FR') }}</span>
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
        <p class="aide-tests">
          Tous vos tests sont aussi listés dans
          <RouterLink :to="{ name: 'mes-tests' }">Mes tests</RouterLink>.
        </p>
      </section>
    </template>
  </section>
</template>

<style scoped>
.retour {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  font-weight: 600;
  color: #0b5c63;
}
.entete {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;
}
h1 {
  margin: 0 0 8px;
}
.meta {
  margin: 0 0 8px;
  color: #64748b;
}
.statut {
  font-weight: 700;
  color: #0f172a;
}
.lien-offre {
  font-weight: 600;
}
.btn-retirer {
  border: 1px solid #e11d48;
  background: #fff;
  color: #be123c;
  padding: 10px 16px;
  border-radius: 8px;
  font-weight: 600;
  cursor: pointer;
}
.btn-retirer:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.bloc {
  margin-bottom: 28px;
  padding: 20px;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #fff;
}
.bloc h2 {
  margin-top: 0;
  font-size: 1.1rem;
}
.actions-pdf {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}
.btn-doc {
  padding: 10px 16px;
  border-radius: 8px;
  border: 1px solid #0b5c63;
  background: #f0fdfa;
  color: #0b5c63;
  font-weight: 600;
  cursor: pointer;
}
.btn-doc:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.lettre-texte h3 {
  font-size: 1rem;
  margin-bottom: 8px;
}
.lettre-texte p {
  white-space: pre-wrap;
  margin: 0;
  color: #334155;
}
.consentement {
  margin: 16px 0 0;
  font-size: 0.9rem;
  color: #64748b;
}
.liste-tests {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.liste-tests li {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 14px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  background: #f8fafc;
}
.liste-tests li div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.limite {
  font-size: 0.9rem;
  color: #64748b;
}
.btn-passer {
  font-weight: 600;
  white-space: nowrap;
}
.vide,
.aide-tests {
  color: #64748b;
  margin: 0;
}
.aide-tests {
  margin-top: 12px;
  font-size: 0.95rem;
}
</style>