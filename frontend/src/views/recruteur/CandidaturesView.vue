<script setup lang="ts">
import { candidaturesParOffre, changerStatutCandidature } from '@/api/candidature'
import { listerMesOffres } from '@/api/offre'
import CommentairesCandidature from '@/components/recruteur/CommentairesCandidature.vue'
import PastilleStatut from '@/components/ui/PastilleStatut.vue'
import PipelineCandidatures from '@/components/recruteur/PipelineCandidatures.vue'
import type { Candidature, Offre, StatutCandidature } from '@/types'
import {
  LIBELLES_STATUT_CANDIDATURE,
  TONS_STATUT_CANDIDATURE,
  TRANSITIONS_STATUT_CANDIDATURE,
} from '@/utils/candidatures'
import { LIBELLES_STATUT_OFFRE } from '@/utils/offres'
import { passagesParCandidature } from '@/api/passage'
import DialogueEntretien from '@/components/recruteur/DialogueEntretien.vue'
import DialogueEnvoiTest from '@/components/recruteur/DialogueEnvoiTest.vue'
import ScoreCorrespondance from '@/components/recruteur/ScoreCorrespondance.vue'
import { LIBELLES_STATUT_PASSAGE } from '@/utils/passages'
import type { PassageTest } from '@/types'
import axios from 'axios'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Select from 'primevue/select'
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'

const peutAgir = (statut: StatutCandidature) => statut === 'EN_COURS' || statut === 'ENTRETIEN'

const candidatureEntretien = ref<Candidature | null>(null)
const candidatureTest = ref<Candidature | null>(null)
const dialogEntretien = ref(false)
const dialogTest = ref(false)
const passages = ref<Record<string, PassageTest[]>>({})

const offres = ref<Offre[]>([])
// Lien depuis « Mes offres » : /recruteur/candidatures?offre=<id> présélectionne l'offre.
const route = useRoute()
const offreDemandee = typeof route.query.offre === 'string' ? route.query.offre : null
const offreId = ref<string | null>(offreDemandee)
const candidatures = ref<Candidature[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')
const erreur = ref<string | null>(null)
const actionId = ref<string | null>(null)

async function chargerOffres() {
  etat.value = 'chargement'
  try {
    offres.value = await listerMesOffres()
    if (offreId.value && !offres.value.some((o) => o.id === offreId.value)) offreId.value = null
    if (!offreId.value && offres.value.length > 0) {
      offreId.value = offres.value[0].id
    }
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
}

let numeroDemande = 0
const chargementCandidatures = ref(false)

async function chargerCandidatures() {
  if (!offreId.value) {
    candidatures.value = []
    return
  }
  erreur.value = null
  // Si l'utilisateur change d'offre pendant le chargement, on ignore l'ancienne réponse.
  const demande = ++numeroDemande
  chargementCandidatures.value = true
  try {
    const liste = await candidaturesParOffre(offreId.value)
    // Les tests de chaque candidature sont chargés en parallèle (et non l'un après l'autre).
    const tests = await Promise.all(liste.map((c) => passagesParCandidature(c.id).catch(() => [] as PassageTest[])))
    if (demande !== numeroDemande) return
    candidatures.value = liste
    passages.value = Object.fromEntries(liste.map((c, i) => [c.id, tests[i] ?? []]))
  } catch {
    if (demande === numeroDemande) erreur.value = 'Les candidatures de cette offre n’ont pas pu être chargées.'
  } finally {
    if (demande === numeroDemande) chargementCandidatures.value = false
  }
}

void chargerOffres()

// Affichage en liste détaillée ou en pipeline (colonnes par étape) ; le choix est retenu.
type ModeAffichage = 'liste' | 'pipeline'
const CLE_MODE = 'affichageCandidatures'
function modeInitial(): ModeAffichage {
  try {
    // Les colonnes sont l'affichage par défaut (maquette) ; la liste reste disponible.
    return localStorage.getItem(CLE_MODE) === 'liste' ? 'liste' : 'pipeline'
  } catch {
    return 'pipeline'
  }
}
const mode = ref<ModeAffichage>(modeInitial())
const modes = computed(() =>
  (['pipeline', 'liste'] as const).map((m) => ({
    valeur: m,
    libelle: m === 'liste' ? 'Liste' : 'Colonnes',
    icone: m === 'liste' ? 'pi pi-list' : 'pi pi-objects-column',
    actif: mode.value === m,
    choisir: () => {
      mode.value = m
      try {
        localStorage.setItem(CLE_MODE, m)
      } catch {
        /* stockage indisponible : le choix vaut pour cette visite */
      }
    },
  })),
)
watch(offreId, () => void chargerCandidatures(), { immediate: true })

const optionsOffres = computed(() =>
  offres.value.map((o) => ({
    label: `${o.titre} (${LIBELLES_STATUT_OFFRE[o.statut]})`,
    value: o.id,
  })),
)

const offreChoisie = computed(() => offres.value.find((o) => o.id === offreId.value) ?? null)
const dateCourte = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'long' })
const titrePage = computed(() => offreChoisie.value?.titre ?? 'Candidatures')
const sousTitre = computed(() => {
  const o = offreChoisie.value
  if (!o) return 'Choisissez une offre pour suivre ses candidatures.'
  const n = candidatures.value.length
  const depuisLe = o.publieeLe ? ` depuis le ${dateCourte.format(new Date(o.publieeLe))}` : ''
  return `${n} candidature${n > 1 ? 's' : ''} reçue${n > 1 ? 's' : ''} à ${o.lieu}${depuisLe}`
})
const lignes = computed(() =>
  candidatures.value.map((c) => ({
    c,
    initiales: c.candidatNom.split(' ').map((m) => m.charAt(0)).join('').slice(0, 2).toUpperCase(),
    statut: LIBELLES_STATUT_CANDIDATURE[c.statut],
    ton: TONS_STATUT_CANDIDATURE[c.statut],
    tests: c.scoreTests != null ? `${c.scoreTests} / 100` : null,
    passages: (passages.value[c.id] ?? []).map((p) => ({
      id: p.id,
      texte: `${p.testTitre} · ${LIBELLES_STATUT_PASSAGE[p.statut]}${p.scoreTotal != null ? ` · ${p.scoreTotal} / 100` : p.statut === 'TERMINE' ? ' · correction à faire' : ''}`,
      copie: p.statut === 'TERMINE' ? { name: 'corriger-passage', params: { id: p.id } } : null,
    })),
    options: optionsStatut(c.statut),
    agir: peutAgir(c.statut),
    nomStatut: `Faire avancer ${c.candidatNom}`,
  })),
)

function choisirStatut(c: Candidature, ev: Event) {
  const select = ev.target as HTMLSelectElement
  const v = select.value as StatutCandidature
  select.value = ''
  if (v) void appliquerStatut(c, v)
}

function optionsStatut(statut: StatutCandidature) {
  const suivants = TRANSITIONS_STATUT_CANDIDATURE[statut] ?? []
  return suivants.map((s) => ({ label: LIBELLES_STATUT_CANDIDATURE[s], value: s }))
}

async function appliquerStatut(candidature: Candidature, nouveau: StatutCandidature) {
  actionId.value = candidature.id
  erreur.value = null
  try {
    const miseAJour = await changerStatutCandidature(candidature.id, nouveau)
    candidatures.value = candidatures.value.map((c) => (c.id === miseAJour.id ? miseAJour : c))
  } catch (e) {
    if (axios.isAxiosError(e) && e.response?.data?.message) {
      erreur.value = e.response.data.message as string
    } else {
      erreur.value = 'Changement de statut refusé.'
    }
  } finally {
    actionId.value = null
  }
}

function ouvrirEntretien(c: Candidature) {
  candidatureEntretien.value = c
  dialogEntretien.value = true
}

function ouvrirTest(c: Candidature) {
  candidatureTest.value = c
  dialogTest.value = true
}

function remplacerCandidature(miseAJour: Candidature) {
  candidatures.value = candidatures.value.map((c) => (c.id === miseAJour.id ? miseAJour : c))
}

async function apresEntretien() {
  await chargerCandidatures()
}

async function apresEnvoiTest() {
  await chargerCandidatures()
}
</script>

<template>
  <section class="page">
    <div class="tete-page">
      <div>
        <h1>{{ titrePage }}</h1>
        <p>{{ sousTitre }}</p>
      </div>
      <div v-if="offres.length > 0" class="choix-offre">
        <label for="choix-offre">Offre</label>
        <Select
          v-model="offreId"
          input-id="choix-offre"
          :options="optionsOffres"
          option-label="label"
          option-value="value"
          placeholder="Choisir une offre"
          class="select-offre"
        />
      </div>
    </div>

    <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>

    <p v-if="etat === 'chargement'" role="status">Chargement des offres…</p>
    <p v-else-if="etat === 'erreur'" class="etat-vide" role="alert">
      <strong>Vos offres n’ont pas pu être chargées.</strong>
      <button type="button" class="lien" @click="chargerOffres">Réessayer</button>
    </p>

    <template v-else>
      <div v-if="offres.length === 0" class="etat-vide">
        <strong>Vous n’avez pas encore d’offre.</strong>
        <p>Les candidatures arrivent ici dès qu’une offre est publiée.</p>
        <RouterLink :to="{ name: 'mes-offres' }" class="bouton">Créer une offre</RouterLink>
      </div>

      <template v-else>
        <div v-if="candidatures.length > 0" class="barre-outils">
          <div class="modes" role="group" aria-label="Affichage">
            <button v-for="m in modes" :key="m.valeur" type="button" :aria-pressed="m.actif" @click="m.choisir">
              <i :class="m.icone" aria-hidden="true" />
              {{ m.libelle }}
            </button>
          </div>
        </div>

        <p v-if="chargementCandidatures && candidatures.length === 0" role="status">Chargement des candidatures…</p>
        <div v-else-if="candidatures.length === 0" class="etat-vide">
          <strong>Aucune candidature pour cette offre.</strong>
          <p>Elles apparaîtront ici dès qu’un candidat postulera.</p>
        </div>

        <PipelineCandidatures
          v-else-if="mode === 'pipeline'"
          :candidatures="candidatures"
          :action-id="actionId"
          @changer="appliquerStatut"
        />

        <ul v-else class="liste">
          <li v-for="l in lignes" :key="l.c.id" class="surface carte">
            <div class="carte-haut">
              <span class="avatar" aria-hidden="true">{{ l.initiales }}</span>
              <div class="identite">
                <strong>{{ l.c.candidatNom }}</strong>
                <a :href="`mailto:${l.c.candidatEmail}`">{{ l.c.candidatEmail }}</a>
              </div>
              <PastilleStatut :ton="l.ton" :libelle="l.statut" />
            </div>

            <div class="carte-corps">
              <ScoreCorrespondance :candidature="l.c" @mise-a-jour="remplacerCandidature" />
              <div class="suivi">
                <h3>Tests</h3>
                <p v-if="l.passages.length === 0" class="discret">Aucun test envoyé.</p>
                <ul v-else class="passages">
                  <li v-for="p in l.passages" :key="p.id">
                    <span>{{ p.texte }}</span>
                    <RouterLink v-if="p.copie" :to="p.copie" class="lien-copie">Voir la copie</RouterLink>
                  </li>
                </ul>
              </div>
            </div>

            <div class="carte-actions">
              <label v-if="l.options.length > 0" class="avancer">
                <span class="visuellement-cache">{{ l.nomStatut }}</span>
                <select :disabled="actionId === l.c.id" @change="(ev) => choisirStatut(l.c, ev)">
                  <option value="">Changer l’étape…</option>
                  <option v-for="opt in l.options" :key="opt.value" :value="opt.value">{{ opt.label }}</option>
                </select>
              </label>
              <template v-if="l.agir">
                <Button label="Planifier un entretien" icon="pi pi-calendar-plus" size="small" @click="ouvrirEntretien(l.c)" />
                <Button label="Envoyer un test" icon="pi pi-send" size="small" severity="secondary" outlined @click="ouvrirTest(l.c)" />
              </template>
            </div>
            <CommentairesCandidature :candidature="l.c" />
          </li>
        </ul>
      </template>
    </template>

    <DialogueEntretien
      v-model:visible="dialogEntretien"
      :candidature="candidatureEntretien"
      @planifie="apresEntretien"
    />
    <DialogueEnvoiTest v-model:visible="dialogTest" :candidature="candidatureTest" @envoye="apresEnvoiTest" />
  </section>
</template>

<style scoped>
.choix-offre {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: min(100%, 320px);
}
.choix-offre label {
  font-size: 14px;
  font-weight: 600;
}
.select-offre {
  width: 100%;
}
.barre-outils {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 20px;
}
.modes {
  display: inline-flex;
  gap: 8px;
}
.modes button {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 44px;
  padding: 0 18px;
  border: 1px solid #9fb6b5;
  border-radius: var(--p-rayon);
  background: #fff;
  color: var(--p-petrole);
  font: 600 15px var(--p-police);
  cursor: pointer;
}
.modes button[aria-pressed='true'] {
  background: var(--p-petrole);
  border-color: var(--p-petrole);
  color: #fff;
}
.liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.carte {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.carte-haut {
  display: flex;
  align-items: center;
  gap: 14px;
}
.avatar {
  width: 44px;
  height: 44px;
  flex-shrink: 0;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--p-teinte);
  color: var(--p-petrole);
  font: 650 15px var(--p-police-titre);
}
.identite {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.identite strong {
  font-size: 18px;
}
.identite a {
  color: var(--p-texte-doux);
  overflow-wrap: anywhere;
}
.carte-corps {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 320px), 1fr));
  gap: 16px 24px;
  align-items: start;
}
.suivi h3 {
  margin: 0 0 8px;
  font-size: 16px;
}
.discret {
  margin: 0;
  color: var(--p-texte-doux);
}
.passages {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.passages li {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
  color: var(--p-texte-doux);
}
.lien-copie {
  font-weight: 600;
  text-decoration: underline;
  text-underline-offset: 3px;
}
.carte-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  padding-top: 16px;
  border-top: 1px solid var(--p-trait);
}
.avancer select {
  min-height: 40px;
  padding: 0 12px;
  border: 1px solid var(--p-champ);
  border-radius: var(--p-rayon);
  background: #fff;
  font: 500 15px var(--p-police);
  color: var(--p-texte);
}
</style>
