<script setup lang="ts">
import { candidaturesParOffre, changerStatutCandidature } from '@/api/candidature'
import { listerMesOffres } from '@/api/offre'
import CommentairesCandidature from '@/components/recruteur/CommentairesCandidature.vue'
import PipelineCandidatures from '@/components/recruteur/PipelineCandidatures.vue'
import type { Candidature, Offre, StatutCandidature } from '@/types'
import {
  LIBELLES_STATUT_CANDIDATURE,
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

async function chargerCandidatures() {
  if (!offreId.value) {
    candidatures.value = []
    return
  }
  erreur.value = null
  try {
    candidatures.value = await candidaturesParOffre(offreId.value)
    passages.value = {}
    for (const c of candidatures.value) {
      try {
        passages.value[c.id] = await passagesParCandidature(c.id)
      } catch {
        passages.value[c.id] = []
      }
    }
  } catch {
    erreur.value = 'Impossible de charger les candidatures pour cette offre.'
  }
}

void chargerOffres()

// Affichage en liste détaillée ou en pipeline (colonnes par étape) ; le choix est retenu.
type ModeAffichage = 'liste' | 'pipeline'
const CLE_MODE = 'affichageCandidatures'
function modeInitial(): ModeAffichage {
  try {
    return localStorage.getItem(CLE_MODE) === 'pipeline' ? 'pipeline' : 'liste'
  } catch {
    return 'liste'
  }
}
const mode = ref<ModeAffichage>(modeInitial())
const modes = computed(() =>
  (['liste', 'pipeline'] as const).map((m) => ({
    valeur: m,
    libelle: m === 'liste' ? 'Liste' : 'Pipeline',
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
    <h1>Candidatures</h1>
    <p class="intro">Sélectionnez une offre pour suivre les dossiers et faire avancer le recrutement.</p>

    <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>

    <p v-if="etat === 'chargement'">Chargement des offres…</p>
    <p v-else-if="etat === 'erreur'">Impossible de charger vos offres (backend démarré ?).</p>

    <template v-else>
      <label class="filtre">
        Offre
        <Select
          v-model="offreId"
          :options="optionsOffres"
          option-label="label"
          option-value="value"
          placeholder="Choisir une offre"
          class="select-offre"
        />
      </label>

      <div v-if="candidatures.length > 0" class="modes" role="group" aria-label="Affichage">
        <button v-for="m in modes" :key="m.valeur" type="button" :aria-pressed="m.actif" @click="m.choisir">
          <i :class="m.icone" aria-hidden="true" />
          {{ m.libelle }}
        </button>
      </div>

      <p v-if="offres.length === 0" class="vide">Aucune offre en back-office.</p>

      <ul v-else-if="candidatures.length === 0" class="vide">Aucune candidature sur cette offre.</ul>

      <PipelineCandidatures
        v-else-if="mode === 'pipeline'"
        :candidatures="candidatures"
        :action-id="actionId"
        @changer="appliquerStatut"
      />

      <ul v-else class="liste">
        <li v-for="c in candidatures" :key="c.id">
          <div class="bloc">
            <div class="infos">
              <strong>{{ c.candidatNom }}</strong>
              <span>{{ c.candidatEmail }}</span>
              <span class="statut">{{ LIBELLES_STATUT_CANDIDATURE[c.statut] }}</span>
              <span v-if="c.scoreTests != null" class="score">Tests : {{ c.scoreTests }} / 100</span>
              <ul v-if="passages[c.id]?.length" class="passages">
                <li v-for="p in passages[c.id]" :key="p.id" class="ligne-passage">
                  <span>
                    {{ p.testTitre }} — {{ LIBELLES_STATUT_PASSAGE[p.statut] }}
                    <span v-if="p.scoreTotal != null">({{ p.scoreTotal }}/100)</span>
                    <span v-else-if="p.statut === 'TERMINE'">(correction en attente)</span>
                  </span>
                  <RouterLink
                    v-if="p.statut === 'TERMINE'"
                    :to="{ name: 'corriger-passage', params: { id: p.id } }"
                    class="lien-copie"
                  >
                    Voir la copie
                  </RouterLink>
                </li>
              </ul>
              <ScoreCorrespondance :candidature="c" @mise-a-jour="remplacerCandidature" />
            </div>
            <div v-if="peutAgir(c.statut)" class="actions">
              <Button size="small" label="Entretien" @click="ouvrirEntretien(c)" />
              <Button size="small" severity="secondary" label="Envoyer test" @click="ouvrirTest(c)" />
            </div>
          </div>
          <select
            v-if="optionsStatut(c.statut).length > 0"
            class="select-statut"
            :disabled="actionId === c.id"
            @change="
              (ev) => {
                const v = (ev.target as HTMLSelectElement).value as StatutCandidature
                if (v) void appliquerStatut(c, v)
                ;(ev.target as HTMLSelectElement).value = ''
              }
            "
          >
            <option value="">Changer le statut…</option>
            <option v-for="opt in optionsStatut(c.statut)" :key="opt.value" :value="opt.value">
              {{ opt.label }}
            </option>
          </select>
          <CommentairesCandidature :candidature="c" />
        </li>
      </ul>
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
.modes {
  display: inline-flex;
  margin-bottom: 16px;
  border: 1px solid #b9cbc9;
  border-radius: 10px;
  overflow: hidden;
}
.modes button {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 40px;
  padding: 0 16px;
  border: 0;
  background: #fff;
  font: inherit;
  font-weight: 600;
  font-size: 14px;
  cursor: pointer;
}
.modes button + button {
  border-left: 1px solid #b9cbc9;
}
.modes button[aria-pressed='true'] {
  background: #0b5c63;
  color: #fff;
}
.modes button:focus-visible {
  outline: 3px solid #0b5c63;
  outline-offset: -3px;
}
.intro {
  color: #64748b;
  margin-top: 0;
}
.filtre {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 20px;
  font-weight: 600;
  max-width: 480px;
}
.select-offre,
.select-statut {
  width: 100%;
  max-width: 280px;
}
.liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.liste li {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding: 16px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  background: #fff;
}
.bloc {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  justify-content: space-between;
  align-items: flex-start;
}
.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.passages {
  margin: 8px 0 0;
  padding-left: 0;
  font-size: 0.9rem;
  color: #64748b;
  list-style: none;
}
.ligne-passage {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 12px;
  margin-bottom: 4px;
}
.lien-copie {
  font-weight: 600;
  font-size: 0.85rem;
}
.infos {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.statut {
  font-weight: 600;
}
.score {
  font-size: 0.9rem;
  color: #64748b;
}
.vide {
  color: #64748b;
  padding: 16px;
  background: #f1f5f9;
  border-radius: 8px;
}
</style>