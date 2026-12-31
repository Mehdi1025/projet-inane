<script setup lang="ts">
import {
  cvCandidature,
  lettrePdfCandidature,
  obtenirCandidature,
  retirerCandidature,
} from '@/api/candidature'
import { mesTests } from '@/api/passage'
import type { Candidature, PassageTest } from '@/types'
import FriseParcours from '@/components/ui/FriseParcours.vue'
import PastilleStatut from '@/components/ui/PastilleStatut.vue'
import { LIBELLES_STATUT_CANDIDAT, parcoursCandidature, TONS_STATUT_CANDIDATURE } from '@/utils/candidatures'
import { LIBELLES_STATUT_PASSAGE } from '@/utils/passages'
import axios from 'axios'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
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

// Retirer est définitif : on demande confirmation avant d'appeler l'API.
const confirmationRetrait = ref(false)
const dateLongue = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' })
const entete = computed(() => {
  const c = candidature.value
  if (!c) return null
  return {
    statut: LIBELLES_STATUT_CANDIDAT[c.statut],
    ton: TONS_STATUT_CANDIDATURE[c.statut],
    envoyee: `Envoyée le ${dateLongue.format(new Date(c.createdAt))}`,
    consentement: dateLongue.format(new Date(c.consentementLe)),
    etapes: parcoursCandidature(c.statut),
  }
})
const formatLimite = new Intl.DateTimeFormat('fr-FR', { weekday: 'long', day: 'numeric', month: 'long', hour: '2-digit', minute: '2-digit' })
const tests = computed(() =>
  passages.value.map((t) => ({
    ...t,
    libelleStatut: LIBELLES_STATUT_PASSAGE[t.statut],
    limite: `À rendre avant le ${formatLimite.format(new Date(t.dateLimite))}`,
    passable: peutPasser(t),
    action: t.statut === 'EN_COURS' ? 'Reprendre le test' : 'Passer le test',
  })),
)

async function retirer() {
  confirmationRetrait.value = false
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

    <p v-if="etat === 'chargement'" role="status">Chargement du dossier…</p>
    <p v-else-if="etat === 'introuvable'" class="etat-vide">
      <strong>Cette candidature est introuvable.</strong>
      Elle a peut-être été supprimée, ou elle ne vous appartient pas.
    </p>
    <p v-else-if="etat === 'erreur'" class="etat-vide" role="alert">
      <strong>Le dossier n’a pas pu être chargé.</strong>
      <button type="button" class="lien" @click="charger">Réessayer</button>
    </p>

    <template v-else-if="candidature && entete">
      <header class="tete-page">
        <div>
          <h1>{{ candidature.offreTitre }}</h1>
          <p class="meta">
            <PastilleStatut :ton="entete.ton" :libelle="entete.statut" />
            <span>{{ entete.envoyee }}</span>
            <RouterLink :to="{ name: 'offre-detail', params: { id: candidature.offreId } }" class="lien-offre">Voir l’offre</RouterLink>
          </p>
        </div>
        <Button
          v-if="peutRetirer"
          label="Retirer ma candidature"
          icon="pi pi-times"
          severity="danger"
          outlined
          :loading="actionRetrait"
          @click="confirmationRetrait = true"
        />
      </header>

      <section class="surface frise-bloc" aria-labelledby="titre-parcours">
        <h2 id="titre-parcours">Où en est ma candidature</h2>
        <FriseParcours :etapes="entete.etapes" />
      </section>

      <div class="grille">
        <section class="surface" aria-labelledby="titre-tests">
          <h2 id="titre-tests">Tests</h2>
          <p v-if="tests.length === 0" class="discret">Aucun test pour cette candidature pour le moment. Vous serez prévenu ici et par notification.</p>
          <ul v-else class="liste-tests">
            <li v-for="t in tests" :key="t.id">
              <div>
                <strong>{{ t.testTitre }}</strong>
                <span class="discret">{{ t.libelleStatut }} · {{ t.limite }}</span>
              </div>
              <RouterLink v-if="t.passable" :to="{ name: 'passer-test', params: { id: t.id } }" class="bouton">{{ t.action }}</RouterLink>
            </li>
          </ul>
          <p class="discret aide-tests">
            Tous vos tests sont aussi dans <RouterLink :to="{ name: 'mes-tests' }">Mes tests</RouterLink>.
          </p>
        </section>

        <section class="surface" aria-labelledby="titre-dossier">
          <h2 id="titre-dossier">Mon dossier</h2>
          <div class="actions-pdf">
            <Button label="Voir mon CV" icon="pi pi-file-pdf" severity="secondary" outlined :loading="actionCv" @click="ouvrirCv" />
            <Button
              v-if="candidature.lettrePdf"
              label="Voir ma lettre"
              icon="pi pi-file-pdf"
              severity="secondary"
              outlined
              :loading="actionLettre"
              @click="ouvrirLettre"
            />
          </div>
          <div v-if="candidature.lettreTexte" class="lettre-texte">
            <h3>Lettre de motivation</h3>
            <p>{{ candidature.lettreTexte }}</p>
          </div>
          <p class="discret">Consentement au traitement de vos données enregistré le {{ entete.consentement }}.</p>
        </section>
      </div>

      <Dialog v-model:visible="confirmationRetrait" modal header="Retirer cette candidature ?" :style="{ width: 'min(460px, 95vw)' }">
        <p class="confirmation">
          Le recruteur ne pourra plus étudier votre dossier pour « {{ candidature.offreTitre }} ». Vous ne pourrez pas annuler ce retrait, mais vous pourrez postuler à d’autres offres.
        </p>
        <template #footer>
          <Button label="Garder ma candidature" text severity="secondary" @click="confirmationRetrait = false" />
          <Button label="Retirer" severity="danger" @click="retirer" />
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
.meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 16px;
  margin-top: 8px !important;
}
.lien-offre {
  font-weight: 600;
  text-decoration: underline;
  text-underline-offset: 3px;
}
.frise-bloc {
  margin-bottom: 24px;
}
.frise-bloc h2 {
  margin-bottom: 24px !important;
}
.grille {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 380px), 1fr));
  gap: 24px;
  align-items: start;
}
.surface h2 {
  font-size: 20px;
}
.discret {
  margin: 0;
  color: var(--p-texte-doux);
}
.liste-tests {
  list-style: none;
  margin: 0 0 16px;
  padding: 0;
}
.liste-tests li {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 0;
  border-top: 1px solid var(--p-trait);
}
.liste-tests li > div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.aide-tests {
  font-size: 15px;
}
.actions-pdf {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 20px;
}
.lettre-texte {
  margin-bottom: 16px;
  padding: 16px;
  border-radius: var(--p-rayon);
  background: var(--p-brume);
}
.lettre-texte h3 {
  margin: 0 0 8px;
  font-size: 16px;
}
.lettre-texte p {
  margin: 0;
  white-space: pre-line;
  line-height: 1.6;
}
.confirmation {
  margin: 0;
  line-height: 1.55;
}
</style>
