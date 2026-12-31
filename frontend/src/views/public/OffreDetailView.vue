<script setup lang="ts">
import { deposerCandidature } from '@/api/candidature'
import { obtenirOffrePublique } from '@/api/offre'
import { useAuthStore } from '@/stores/auth'
import type { ApiError, Offre } from '@/types'
import { depuis } from '@/utils/dates'
import { fourchetteSalaire, LIBELLES_CONTRAT } from '@/utils/offres'
import axios from 'axios'
import Message from 'primevue/message'
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'

const props = defineProps<{ id: string }>()

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const offre = ref<Offre | null>(null)
const etat = ref<'chargement' | 'pret' | 'introuvable' | 'erreur'>('chargement')

const cv = ref<File | null>(null)
const lettre = ref<File | null>(null)
const lettreTexte = ref('')
const consentement = ref(false)
const envoi = ref(false)
const succes = ref<string | null>(null)
const erreurDepot = ref<string | null>(null)

onMounted(async () => {
  try {
    offre.value = await obtenirOffrePublique(props.id)
    etat.value = 'pret'
  } catch (e) {
    if (axios.isAxiosError(e) && e.response?.status === 404) {
      etat.value = 'introuvable'
    } else {
      etat.value = 'erreur'
    }
  }
})

const meta = computed(() => {
  if (!offre.value) return null
  const o = offre.value
  return {
    contrat: LIBELLES_CONTRAT[o.typeContrat],
    salaire: fourchetteSalaire(o),
    date: o.publieeLe ? depuis(o.publieeLe) : null,
    recruteur: o.recruteurNom,
  }
})

const peutPostuler = computed(() => auth.estConnecte && auth.estCandidat)
const redirectConnexion = computed(() => ({
  name: 'connexion',
  query: { redirect: route.fullPath },
}))
const redirectInscription = computed(() => ({
  name: 'inscription',
  query: { redirect: route.fullPath },
}))

function fichierCv(event: Event) {
  const input = event.target as HTMLInputElement
  cv.value = input.files?.[0] ?? null
}

function fichierLettre(event: Event) {
  const input = event.target as HTMLInputElement
  lettre.value = input.files?.[0] ?? null
}

async function envoyerCandidature() {
  erreurDepot.value = null
  succes.value = null
  if (!offre.value || !cv.value) {
    erreurDepot.value = 'Le CV (PDF, 5 Mo max.) est obligatoire.'
    return
  }
  if (!consentement.value) {
    erreurDepot.value = 'Vous devez accepter le traitement de vos données pour postuler.'
    return
  }
  envoi.value = true
  try {
    await deposerCandidature({
      offreId: offre.value.id,
      cv: cv.value,
      lettreTexte: lettreTexte.value.trim() || undefined,
      lettre: lettre.value ?? undefined,
      consentementRgpd: true,
    })
    succes.value = 'Votre candidature a bien été enregistrée.'
    await router.push({ name: 'mes-candidatures' })
  } catch (e) {
    if (axios.isAxiosError(e) && e.response?.data) {
      const data = e.response.data as ApiError
      erreurDepot.value = data.message ?? 'Envoi impossible.'
    } else {
      erreurDepot.value = 'Envoi impossible. Vérifiez que le backend est démarré.'
    }
  } finally {
    envoi.value = false
  }
}
</script>

<template>
  <article v-if="etat === 'chargement'" class="conteneur page-detail" aria-busy="true">
    <p class="message">Chargement de l’offre…</p>
  </article>

  <article v-else-if="etat === 'introuvable'" class="conteneur page-detail">
    <h1>Offre introuvable</h1>
    <p>Cette offre n’existe pas ou n’est plus publiée.</p>
    <RouterLink :to="{ name: 'offres' }">Retour aux offres</RouterLink>
  </article>

  <article v-else-if="etat === 'erreur'" class="conteneur page-detail">
    <h1>Erreur</h1>
    <p>L’offre n’a pas pu être chargée. Vérifiez votre connexion puis réessayez.</p>
    <RouterLink :to="{ name: 'offres' }">Retour aux offres</RouterLink>
  </article>

  <article v-else-if="offre && meta" class="conteneur page-detail">
    <p class="fil">
      <RouterLink :to="{ name: 'offres' }">Offres</RouterLink>
      <span aria-hidden="true">/</span>
      <span>{{ offre.titre }}</span>
    </p>

    <header class="entete-offre">
      <h1>{{ offre.titre }}</h1>
      <ul class="meta">
        <li>{{ offre.lieu }}</li>
        <li>{{ meta.contrat }}</li>
        <li v-if="meta.salaire">{{ meta.salaire }}</li>
        <li v-if="meta.date">Publiée {{ meta.date.toLowerCase() }}</li>
        <li>Recruteur : {{ meta.recruteur }}</li>
      </ul>
    </header>

    <div class="colonnes">
    <section class="corps" aria-labelledby="description-offre">
      <h2 id="description-offre">Description</h2>
      <p class="description">{{ offre.description }}</p>
      <h3 v-if="offre.competences.length > 0">Compétences recherchées</h3>
      <ul v-if="offre.competences.length > 0" class="tags">
        <li v-for="comp in offre.competences" :key="comp">{{ comp }}</li>
      </ul>
    </section>

    <section class="candidature" aria-labelledby="postuler">
      <h2 id="postuler">Postuler</h2>

      <p v-if="!auth.estConnecte" class="message">
        <RouterLink :to="redirectConnexion">Connectez-vous</RouterLink>
        ou
        <RouterLink :to="redirectInscription">créez un compte candidat</RouterLink>
        pour envoyer votre dossier.
      </p>

      <p v-else-if="!peutPostuler" class="message">
        Seuls les comptes candidat peuvent postuler depuis cette page.
      </p>

      <form v-else class="formulaire" @submit.prevent="envoyerCandidature">
        <Message v-if="erreurDepot" severity="error" :closable="false">{{ erreurDepot }}</Message>
        <Message v-if="succes" severity="success" :closable="false">{{ succes }}</Message>

        <label>
          CV (PDF, 5 Mo max.) *
          <input type="file" accept="application/pdf,.pdf" required @change="fichierCv" />
        </label>

        <label>
          Lettre de motivation (texte)
          <textarea v-model="lettreTexte" rows="5" placeholder="Quelques lignes pour vous présenter…" />
        </label>

        <label>
          Ou lettre en PDF (optionnel)
          <input type="file" accept="application/pdf,.pdf" @change="fichierLettre" />
        </label>

        <label class="consentement">
          <input v-model="consentement" type="checkbox" />
          J’accepte que mes données soient traitées pour ce recrutement (RGPD).
        </label>

        <button type="submit" class="btn btn-or" :disabled="envoi">
          {{ envoi ? 'Envoi…' : 'Envoyer ma candidature' }}
        </button>
      </form>
    </section>
    </div>
  </article>
</template>

<style scoped>
.page-detail {
  padding-block: clamp(24px, 4vw, 48px);
  display: flex;
  flex-direction: column;
  gap: 28px;
}
.fil {
  margin: 0;
  color: var(--texte-doux);
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.entete-offre h1 {
  font-size: clamp(28px, 4vw, 40px);
}
.meta {
  list-style: none;
  margin: 12px 0 0;
  padding: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
  color: var(--texte-doux);
}
.colonnes {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(300px, 1fr);
  gap: 32px;
  align-items: start;
}
.corps h2,
.candidature h2 {
  font-size: 24px;
}
.corps h2 {
  margin-bottom: 12px;
}
.corps h3 {
  margin-top: 28px;
  font-size: 18px;
}
.description {
  white-space: pre-wrap;
  margin: 0;
  max-width: 70ch;
  line-height: 1.65;
}
.candidature {
  position: sticky;
  top: 24px;
}
@media (max-width: 900px) {
  .colonnes {
    grid-template-columns: minmax(0, 1fr);
  }
  .candidature {
    position: static;
  }
}
.tags {
  list-style: none;
  margin: 12px 0 0;
  padding: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.tags li {
  background: var(--brume);
  padding: 6px 12px;
  border-radius: 999px;
  font-size: 14px;
  font-weight: 600;
}
.candidature {
  padding: 24px;
  border-radius: 16px;
  background: var(--brume);
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.formulaire {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 520px;
}
.formulaire label {
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-weight: 600;
  font-size: 14px;
}
.consentement {
  flex-direction: row !important;
  align-items: flex-start;
  gap: 10px !important;
  font-weight: 500 !important;
}
textarea {
  font: inherit;
  padding: 10px 12px;
  border-radius: var(--rayon);
  border: 1px solid var(--trait);
  resize: vertical;
}
.message {
  margin: 0;
  padding: 16px 20px;
  border-radius: 12px;
  background: var(--surface);
}
</style>