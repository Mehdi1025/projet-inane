<script setup lang="ts">
import { obtenirAnalyseCv, recalculerScore, relancerAnalyseCv } from '@/api/ia'
import type { AnalyseCv, Candidature } from '@/types'
import { ilYa, libelleFinExperience } from '@/utils/dates'
import axios from 'axios'
import { computed, ref } from 'vue'

// Score de correspondance CV / offre (M8) et analyse du CV (M7), pour le recruteur et les RH.
// Le score aide à décider : il ne classe ni n'écarte personne automatiquement.
const props = defineProps<{ candidature: Candidature }>()
const emit = defineEmits<{ miseAJour: [candidature: Candidature] }>()

const recalcul = ref(false)
const erreurScore = ref<string | null>(null)

async function recalculer() {
  recalcul.value = true
  erreurScore.value = null
  try {
    emit('miseAJour', await recalculerScore(props.candidature.id))
  } catch {
    erreurScore.value = 'Le recalcul a échoué. Réessayez dans un instant.'
  } finally {
    recalcul.value = false
  }
}

const score = computed(() => props.candidature.scoreCv)
const enCalcul = computed(() => score.value === null)
const calcule = computed(() => score.value?.statut === 'CALCULE')
const sansCompetences = computed(() => score.value?.statut === 'SANS_COMPETENCES')
const illisible = computed(() => score.value?.statut === 'CV_ILLISIBLE')
const pourcentage = computed(() => `${score.value?.score ?? 0} %`)
const largeurBarre = computed(() => ({ width: `${score.value?.score ?? 0}%` }))
const trouvees = computed(() => score.value?.competencesTrouvees ?? [])
const manquantes = computed(() => score.value?.competencesManquantes ?? [])
const resume = computed(() => {
  const total = trouvees.value.length + manquantes.value.length
  return `${trouvees.value.length} compétence${trouvees.value.length > 1 ? 's' : ''} sur ${total}`
})
const libelleRecalcul = computed(() => (recalcul.value ? 'Calcul…' : 'Recalculer'))

// --- Analyse du CV (M7), chargée seulement à la demande ---
const analyseOuverte = ref(false)
const analyse = ref<AnalyseCv | null>(null)
const etatAnalyse = ref<'repos' | 'chargement' | 'absente' | 'erreur'>('repos')

async function chargerAnalyse(relancer = false) {
  etatAnalyse.value = 'chargement'
  try {
    const id = props.candidature.id
    analyse.value = relancer ? await relancerAnalyseCv(id) : await obtenirAnalyseCv(id)
    etatAnalyse.value = 'repos'
  } catch (e) {
    analyse.value = null
    etatAnalyse.value = axios.isAxiosError(e) && e.response?.status === 404 ? 'absente' : 'erreur'
  }
}

function basculerAnalyse() {
  analyseOuverte.value = !analyseOuverte.value
  if (analyseOuverte.value && !analyse.value) void chargerAnalyse()
}

const idPanneau = computed(() => `analyse-${props.candidature.id}`)
const libelleAnalyse = computed(() => (analyseOuverte.value ? 'Masquer l’analyse du CV' : 'Voir l’analyse du CV'))
const chargementAnalyse = computed(() => etatAnalyse.value === 'chargement')
const analyseAbsente = computed(() => etatAnalyse.value === 'absente')
const analyseErreur = computed(() => etatAnalyse.value === 'erreur')
const analyseEnAttente = computed(() => analyse.value?.statut === 'EN_ATTENTE')
const analyseEchec = computed(() => analyse.value?.statut === 'ECHEC')
const analyseTerminee = computed(() => analyse.value?.statut === 'TERMINEE')
const competencesCv = computed(() => analyse.value?.competences ?? [])
const experiences = computed(() =>
  (analyse.value?.experiences ?? []).map((x, i) => ({
    cle: `${i}-${x.poste}`,
    titre: [x.poste, x.entreprise].filter(Boolean).join(', '),
    periode: [x.debut, libelleFinExperience(x.fin)].filter(Boolean).join(' – '),
  })),
)
const formations = computed(() =>
  (analyse.value?.formations ?? []).map((f, i) => ({
    cle: `${i}-${f.diplome}`,
    texte: [f.diplome, f.etablissement, f.annee].filter(Boolean).join(', '),
  })),
)
const majAnalyse = computed(() => (analyse.value ? `Mis à jour ${ilYa(analyse.value.misAJourLe).toLowerCase()}` : ''))
</script>

<template>
  <section class="ia" aria-label="Aide à la lecture du CV">
    <div class="entete">
      <span class="titre"><i class="pi pi-sparkles" aria-hidden="true" /> Correspondance avec l’offre</span>
      <button type="button" class="lien" :disabled="recalcul" @click="recalculer">{{ libelleRecalcul }}</button>
    </div>

    <p v-if="enCalcul" class="neutre">Score en cours de calcul.</p>

    <div v-else-if="calcule" class="score">
      <div class="ligne">
        <strong class="pourcentage">{{ pourcentage }}</strong>
        <span>{{ resume }}</span>
      </div>
      <div class="jauge" role="img" :aria-label="`Correspondance : ${pourcentage}`">
        <span :style="largeurBarre" />
      </div>
      <ul class="puces" aria-label="Compétences de l’offre">
        <li v-for="c in trouvees" :key="`t-${c}`" class="trouvee"><i class="pi pi-check" aria-hidden="true" />{{ c }}<span class="visuellement-cache"> (trouvée)</span></li>
        <li v-for="c in manquantes" :key="`m-${c}`" class="manquante">{{ c }}<span class="visuellement-cache"> (absente du CV)</span></li>
      </ul>
    </div>

    <p v-else-if="sansCompetences" class="neutre">Pas de compétences sur l’offre : aucun score possible.</p>

    <div v-else-if="illisible">
      <p class="alerte"><i class="pi pi-exclamation-triangle" aria-hidden="true" /> CV illisible, à lire manuellement.</p>
      <ul class="puces" aria-label="Compétences attendues">
        <li v-for="c in manquantes" :key="`a-${c}`" class="manquante">{{ c }}</li>
      </ul>
    </div>

    <p v-if="erreurScore" class="alerte" role="alert">{{ erreurScore }}</p>

    <button type="button" class="lien" :aria-expanded="analyseOuverte" :aria-controls="idPanneau" @click="basculerAnalyse">
      {{ libelleAnalyse }}
    </button>

    <div v-if="analyseOuverte" :id="idPanneau" class="analyse">
      <p v-if="chargementAnalyse" class="neutre" role="status">Chargement de l’analyse…</p>
      <p v-else-if="analyseAbsente" class="neutre">L’analyse n’est pas encore disponible.</p>
      <p v-else-if="analyseErreur" class="alerte" role="alert">
        L’analyse n’a pas pu être chargée.
        <button type="button" class="lien" @click="chargerAnalyse()">Réessayer</button>
      </p>
      <p v-else-if="analyseEnAttente" class="neutre">Analyse en cours, revenez dans quelques minutes.</p>
      <p v-else-if="analyseEchec" class="alerte">
        L’analyse a échoué.
        <button type="button" class="lien" @click="chargerAnalyse(true)">Relancer l’analyse</button>
      </p>
      <template v-else-if="analyseTerminee">
        <h4>Compétences repérées</h4>
        <ul class="puces">
          <li v-for="c in competencesCv" :key="c">{{ c }}</li>
        </ul>
        <h4>Expériences</h4>
        <ul class="lignes">
          <li v-for="x in experiences" :key="x.cle"><strong>{{ x.titre }}</strong> <span>{{ x.periode }}</span></li>
        </ul>
        <h4>Formations</h4>
        <ul class="lignes">
          <li v-for="f in formations" :key="f.cle">{{ f.texte }}</li>
        </ul>
        <p class="note">{{ majAnalyse }}. Informations extraites automatiquement : vérifiez-les dans le CV.</p>
      </template>
    </div>

    <p class="note">Aide à la décision : le score ne remplace pas la lecture du dossier.</p>
  </section>
</template>

<style scoped>
.ia {
  margin-top: 8px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #f4faf9;
  border: 1px solid #d3e4e2;
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-width: 520px;
}
.entete {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}
.titre {
  font-weight: 650;
  color: #0a4a50;
  display: inline-flex;
  gap: 6px;
  align-items: center;
}
.lien {
  align-self: flex-start;
  border: 0;
  background: none;
  padding: 4px 0;
  min-height: 32px;
  color: #0b5c63;
  font: inherit;
  font-weight: 600;
  text-decoration: underline;
  cursor: pointer;
}
.lien:disabled {
  color: #4a6166;
  cursor: wait;
}
.lien:focus-visible {
  outline: 3px solid #0b5c63;
  outline-offset: 2px;
}
.ligne {
  display: flex;
  align-items: baseline;
  gap: 10px;
  color: #4a6166;
  font-size: 0.9rem;
}
.pourcentage {
  font-size: 1.5rem;
  color: #10262b;
  font-variant-numeric: tabular-nums;
}
.jauge {
  height: 8px;
  border-radius: 4px;
  background: #dce5e3;
  overflow: hidden;
  margin: 4px 0 8px;
}
.jauge span {
  display: block;
  height: 100%;
  background: #0b5c63;
}
.puces {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.puces li {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 0.85rem;
  font-weight: 600;
  padding: 4px 8px;
  border-radius: 6px;
  background: #e6eceb;
  color: #3d5459;
}
.puces .trouvee {
  background: #ddf0e3;
  color: #1e6b42;
}
.puces .manquante {
  background: #fff;
  border: 1px dashed #8aa3a3;
  color: #4a6166;
}
.neutre,
.note {
  margin: 0;
  color: #4a6166;
  font-size: 0.9rem;
}
.note {
  font-size: 0.8rem;
}
.alerte {
  margin: 0;
  color: #8e2e1b;
  font-size: 0.9rem;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
}
.analyse {
  border-top: 1px solid #d3e4e2;
  padding-top: 8px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
h4 {
  margin: 6px 0 0;
  font-size: 0.9rem;
}
.lignes {
  margin: 0;
  padding-left: 18px;
  font-size: 0.9rem;
}
.lignes span {
  color: #4a6166;
}
.visuellement-cache {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
  white-space: nowrap;
}
</style>
