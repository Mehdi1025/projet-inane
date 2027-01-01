<script setup lang="ts">
import {
  obtenirEvolution,
  obtenirTableauDeBord,
  telechargerExportStatistiquesCsv,
} from '@/api/statistique'
import GraphiqueBarres from '@/components/statistiques/GraphiqueBarres.vue'
import type { PointEvolution, StatutCandidature, StatutOffre, TableauDeBord } from '@/types'
import { LIBELLES_STATUT_CANDIDATURE } from '@/utils/candidatures'
import { LIBELLES_STATUT_OFFRE } from '@/utils/offres'
import { computed, onMounted, ref } from 'vue'

// F11 — tableau de bord statistique (API A8). Chaque graphique a un titre qui donne
// le constat, la valeur écrite au bout des barres et un tableau des données.

const PETROLE = '#0b5c63'
const GRIS = '#9aaeac'
const PERIODES = [6, 12] as const

const stats = ref<TableauDeBord | null>(null)
const evolution = ref<PointEvolution[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')
const periode = ref<(typeof PERIODES)[number]>(6)
const chargementEvolution = ref(false)
const exportCsvEnCours = ref(false)
const erreurExportCsv = ref<string | null>(null)

async function exporterCsv() {
  exportCsvEnCours.value = true
  erreurExportCsv.value = null
  try {
    await telechargerExportStatistiquesCsv()
  } catch {
    erreurExportCsv.value = 'Le téléchargement CSV a échoué. Réessayez dans un instant.'
  } finally {
    exportCsvEnCours.value = false
  }
}

async function charger() {
  etat.value = 'chargement'
  try {
    const [tb, evo] = await Promise.all([obtenirTableauDeBord(), obtenirEvolution(periode.value)])
    stats.value = tb
    evolution.value = evo
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
}
onMounted(charger)

async function changerPeriode(mois: (typeof PERIODES)[number]) {
  if (mois === periode.value) return
  periode.value = mois
  chargementEvolution.value = true
  try {
    evolution.value = await obtenirEvolution(mois)
  } finally {
    chargementEvolution.value = false
  }
}

// --- Mise en forme française ---
const nombre = new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 1 })
const pourcent = (v: number) => `${nombre.format(v)} %`
/** « 1 candidature acceptée », « 9 candidatures acceptées » (pluriel donné si irrégulier). */
const pluriel = (n: number, singulier: string, plurielForme = singulier.replace(/(\S+)/g, '$1s')) =>
  `${n} ${n > 1 ? plurielForme : singulier}`
const nomMois = (mois: string, format: 'short' | 'long') => {
  const [annee, m] = mois.split('-').map(Number)
  return new Date(annee, m - 1, 1).toLocaleDateString('fr-FR', { month: format })
}
const majuscule = (texte: string) => texte.charAt(0).toUpperCase() + texte.slice(1)

// --- Chiffres clés ---
const tuiles = computed(() => {
  const s = stats.value
  if (!s) return []
  const publiees = s.offres.parStatut.PUBLIEE ?? 0
  const acceptees = s.candidatures.parStatut.ACCEPTEE ?? 0
  const rejetees = s.candidatures.parStatut.REJETEE ?? 0
  return [
    { libelle: 'Candidatures', valeur: String(s.candidatures.total), detail: `pour ${pluriel(publiees, 'offre publiée')}` },
    { libelle: 'Taux d’acceptation', valeur: pourcent(s.candidatures.tauxConversion), detail: pluriel(acceptees, 'candidature acceptée') },
    { libelle: 'Taux de refus', valeur: pourcent(s.candidatures.tauxRejet), detail: pluriel(rejetees, 'candidature non retenue', 'candidatures non retenues') },
    {
      libelle: 'Intégrations',
      valeur: pourcent(s.onboarding.progressionMoyenne),
      detail: `d’avancement moyen, ${s.onboarding.enCours} en cours, ${pluriel(s.onboarding.termines, 'terminée')}`,
    },
  ]
})

// --- Évolution mensuelle ---
const evo = computed(() => {
  const points = evolution.value
  const max = Math.max(0, ...points.map((p) => p.candidatures))
  const total = points.reduce((somme, p) => somme + p.candidatures, 0)
  const meilleur = points.find((p) => p.candidatures === max)
  const titre =
    total === 0
      ? `Aucune candidature sur les ${periode.value} derniers mois`
      : `${majuscule(nomMois(meilleur!.mois, 'long'))} est le mois le plus actif`
  const libelles = points.map((p) => nomMois(p.mois, 'short'))
  return {
    titre,
    sousTitre: `${pluriel(total, 'candidature reçue')} sur ${periode.value} mois. Le mois en cours est compté jusqu’à aujourd’hui.`,
    libelles,
    valeurs: points.map((p) => p.candidatures),
    couleurs: points.map(() => PETROLE),
    resume: points.map((p, i) => `${libelles[i]} : ${p.candidatures}`).join(', '),
  }
})
const boutonsPeriode = computed(() =>
  PERIODES.map((m) => ({ mois: m, libelle: `${m} mois`, actif: m === periode.value, choisir: () => changerPeriode(m) })),
)

// --- Candidatures par étape ---
const ORDRE_ETAPES: StatutCandidature[] = ['RECUE', 'EN_COURS', 'ENTRETIEN', 'ACCEPTEE', 'REJETEE', 'RETIREE']
const SORTIES: StatutCandidature[] = ['REJETEE', 'RETIREE']
const etapes = computed(() => {
  const parStatut = stats.value?.candidatures.parStatut
  const valeurs = ORDRE_ETAPES.map((st) => parStatut?.[st] ?? 0)
  const libelles = ORDRE_ETAPES.map((st) => LIBELLES_STATUT_CANDIDATURE[st])
  const recues = parStatut?.RECUE ?? 0
  return {
    titre:
      recues > 0
        ? `${pluriel(recues, 'candidature attend', 'candidatures attendent')} un premier examen`
        : 'Toutes les candidatures ont été examinées',
    libelles,
    valeurs,
    couleurs: ORDRE_ETAPES.map((st) => (SORTIES.includes(st) ? GRIS : PETROLE)),
    resume: libelles.map((l, i) => `${l} : ${valeurs[i]}`).join(', '),
  }
})

// --- Offres ---
const STATUTS_OFFRE: StatutOffre[] = ['PUBLIEE', 'BROUILLON', 'CLOTUREE', 'ARCHIVEE']
const offresParStatut = computed(() =>
  STATUTS_OFFRE.map((st) => ({ statut: st, libelle: LIBELLES_STATUT_OFFRE[st] ?? st, nombre: stats.value?.offres.parStatut[st] ?? 0 })).filter(
    (o) => o.nombre > 0,
  ),
)
const totalOffres = computed(() => pluriel(stats.value?.offres.total ?? 0, 'offre'))
const lignesOffres = computed(() =>
  [...(stats.value?.parOffre ?? [])]
    .sort((a, b) => b.candidatures - a.candidatures)
    .map((o) => ({
      id: o.offreId,
      titre: o.titre,
      statut: LIBELLES_STATUT_OFFRE[o.statut] ?? o.statut,
      candidatures: o.candidatures,
      acceptees: o.acceptees,
      taux: pourcent(o.tauxConversion),
      largeur: { width: `${Math.min(100, o.tauxConversion)}%` },
    })),
)
const titreOffres = computed(() => {
  const premiere = lignesOffres.value[0]
  return premiere && premiere.candidatures > 0
    ? `« ${premiere.titre} » reçoit le plus de candidatures`
    : 'Candidatures par offre'
})
const aDesOffres = computed(() => lignesOffres.value.length > 0)
const chargement = computed(() => etat.value === 'chargement')
const erreur = computed(() => etat.value === 'erreur')
const pret = computed(() => etat.value === 'pret' && stats.value !== null)
</script>

<template>
  <section class="page tableau">
    <div class="entete">
      <div class="entete-texte">
        <h1>Tableau de bord</h1>
        <p class="sous-titre">Recrutement et intégration, toutes offres confondues.</p>
      </div>
      <button
        type="button"
        class="bouton-export"
        :disabled="exportCsvEnCours || chargement"
        @click="exporterCsv"
      >
        {{ exportCsvEnCours ? 'Export…' : 'Télécharger le CSV' }}
      </button>
    </div>
    <p v-if="erreurExportCsv" class="erreur-export" role="alert">{{ erreurExportCsv }}</p>

    <div v-if="chargement" class="squelette" role="status" aria-label="Chargement des statistiques">
      <span v-for="n in 4" :key="n" />
    </div>

    <p v-else-if="erreur" class="erreur" role="alert">
      Les statistiques n’ont pas pu être chargées. Vérifiez que le serveur est démarré, puis
      <button type="button" class="lien-bouton" @click="charger">réessayez</button>.
    </p>

    <template v-else-if="pret">
      <section class="tuiles" aria-label="Chiffres clés">
        <article v-for="t in tuiles" :key="t.libelle" class="tuile">
          <h2>{{ t.libelle }}</h2>
          <p class="valeur">{{ t.valeur }}</p>
          <p class="detail">{{ t.detail }}</p>
        </article>
      </section>

      <div class="grille">
        <section class="bloc large" aria-labelledby="titre-evolution">
          <div class="bloc-entete">
            <div>
              <h2 id="titre-evolution">{{ evo.titre }}</h2>
              <p class="sous-titre">{{ evo.sousTitre }}</p>
            </div>
            <div class="periodes" role="group" aria-label="Période">
              <button
                v-for="b in boutonsPeriode"
                :key="b.mois"
                type="button"
                :aria-pressed="b.actif"
                :disabled="chargementEvolution"
                @click="b.choisir"
              >
                {{ b.libelle }}
              </button>
            </div>
          </div>
          <GraphiqueBarres
            :libelles="evo.libelles"
            :valeurs="evo.valeurs"
            :couleurs="evo.couleurs"
            :resume="`Candidatures par mois : ${evo.resume}`"
            entete-libelle="Mois"
            entete-valeur="Candidatures"
          />
        </section>

        <section class="bloc" aria-labelledby="titre-etapes">
          <h2 id="titre-etapes">{{ etapes.titre }}</h2>
          <p class="sous-titre">Candidatures par étape. En gris, celles qui sont sorties du processus.</p>
          <GraphiqueBarres
            horizontal
            :hauteur="280"
            :libelles="etapes.libelles"
            :valeurs="etapes.valeurs"
            :couleurs="etapes.couleurs"
            :resume="`Candidatures par étape : ${etapes.resume}`"
            entete-libelle="Étape"
            entete-valeur="Candidatures"
          />
        </section>
      </div>

      <section class="bloc" aria-labelledby="titre-offres">
        <div class="bloc-entete">
          <div>
            <h2 id="titre-offres">{{ titreOffres }}</h2>
            <p class="sous-titre">{{ totalOffres }} au total, triées par nombre de candidatures.</p>
          </div>
          <ul class="puces" aria-label="Offres par statut">
            <li v-for="o in offresParStatut" :key="o.statut">
              {{ o.libelle }} <strong>{{ o.nombre }}</strong>
            </li>
          </ul>
        </div>

        <div v-if="aDesOffres" class="defilement">
          <table class="offres">
            <thead>
              <tr>
                <th scope="col" style="width: 40%">Offre</th>
                <th scope="col" style="width: 14%">Statut</th>
                <th scope="col" class="nombre" style="width: 14%">Candidatures</th>
                <th scope="col" class="nombre" style="width: 12%">Acceptées</th>
                <th scope="col" style="width: 20%">Taux d’acceptation</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="l in lignesOffres" :key="l.id">
                <th scope="row">{{ l.titre }}</th>
                <td>{{ l.statut }}</td>
                <td class="nombre">{{ l.candidatures }}</td>
                <td class="nombre">{{ l.acceptees }}</td>
                <td>
                  <span class="taux">
                    <span class="jauge" aria-hidden="true"><span :style="l.largeur" /></span>
                    {{ l.taux }}
                  </span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <p v-else class="vide">Aucune offre n’a encore reçu de candidature.</p>
      </section>
    </template>
  </section>
</template>

<style scoped>
.tableau {
  display: flex;
  flex-direction: column;
  gap: 24px;
  max-width: 1120px;
}
.entete {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px 16px;
}
.entete h1 {
  margin: 0 0 4px;
}
.bouton-export {
  min-height: 40px;
  padding: 0 16px;
  border-radius: 20px;
  border: 1px solid #0b5c63;
  background: #0b5c63;
  color: #fff;
  font: inherit;
  font-size: 0.9rem;
  font-weight: 600;
  cursor: pointer;
}
.bouton-export:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}
.bouton-export:focus-visible {
  outline: 3px solid #0b5c63;
  outline-offset: 2px;
}
.erreur-export {
  margin: -12px 0 0;
  color: #8b2e2e;
  font-size: 0.9rem;
}
h2 {
  margin: 0;
  font-size: 1.1rem;
  line-height: 1.3;
  color: #10262b;
}
.sous-titre {
  margin: 4px 0 0;
  color: #4a6166;
  font-size: 0.9rem;
}
.tuiles {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  background: #fff;
  border: 1px solid var(--p-trait-leger);
  border-radius: var(--p-rayon-surface);
  box-shadow: var(--p-ombre);
  overflow: hidden;
}
.tuile {
  padding: 18px 20px;
  border-left: 1px solid #e3ebea;
  margin-left: -1px;
}
.tuile h2 {
  font-size: 0.95rem;
  font-weight: 600;
  color: #4a6166;
}
.valeur {
  margin: 6px 0 2px;
  font-size: 2rem;
  font-weight: 700;
  color: #10262b;
  font-variant-numeric: tabular-nums;
}
.detail {
  margin: 0;
  font-size: 0.85rem;
  color: #4a6166;
}
.grille {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 420px), 1fr));
  gap: 24px;
}
.bloc {
  background: #fff;
  border: 1px solid var(--p-trait-leger);
  border-radius: var(--p-rayon-surface);
  box-shadow: var(--p-ombre);
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-width: 0;
}
.bloc-entete {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}
.periodes {
  display: flex;
  gap: 6px;
}
.periodes button {
  min-height: 36px;
  padding: 0 12px;
  border-radius: 18px;
  border: 1px solid #b9cbc9;
  background: #fff;
  color: #10262b;
  font: inherit;
  font-size: 0.9rem;
  font-weight: 600;
  cursor: pointer;
}
.periodes button[aria-pressed='true'] {
  background: #0b5c63;
  border-color: #0b5c63;
  color: #fff;
}
.periodes button:focus-visible,
.lien-bouton:focus-visible {
  outline: 3px solid #0b5c63;
  outline-offset: 2px;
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
  background: #eef2f1;
  border-radius: 6px;
  padding: 5px 10px;
  font-size: 0.85rem;
  color: #3d5459;
}
.defilement {
  overflow-x: auto;
}
.offres {
  width: 100%;
  min-width: 600px;
  border-collapse: separate;
  border-spacing: 0;
  font-size: 0.95rem;
}
.offres th,
.offres td {
  text-align: left;
  padding: 10px 12px;
  border-bottom: 1px solid #e3ebea;
  font-weight: 400;
}
.offres thead th {
  font-size: 0.85rem;
  font-weight: 600;
  color: #4a6166;
  border-bottom-color: #b9cbc9;
}
.offres tbody th {
  font-weight: 600;
}
.offres tbody tr:last-child > * {
  border-bottom: 0;
}
.nombre {
  text-align: right !important;
  font-variant-numeric: tabular-nums;
}
.taux {
  display: flex;
  align-items: center;
  gap: 10px;
  font-variant-numeric: tabular-nums;
}
.jauge {
  flex: 1;
  max-width: 120px;
  height: 8px;
  border-radius: 4px;
  background: #e3ebea;
  overflow: hidden;
}
.jauge span {
  display: block;
  height: 100%;
  background: #0b5c63;
  border-radius: 0 4px 4px 0;
}
.vide {
  margin: 0;
  padding: 16px;
  border-radius: 8px;
  background: #f2f6f5;
  color: #4a6166;
}
.erreur {
  padding: 16px;
  border-radius: 8px;
  background: #f9e3dd;
  color: #8e2e1b;
}
.lien-bouton {
  border: 0;
  padding: 0;
  background: none;
  color: inherit;
  font: inherit;
  font-weight: 600;
  text-decoration: underline;
  cursor: pointer;
}
.squelette {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 16px;
}
.squelette span {
  height: 110px;
  border-radius: 12px;
  background: #eef2f1;
}
</style>
