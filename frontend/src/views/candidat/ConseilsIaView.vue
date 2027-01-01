<script setup lang="ts">
import { demanderConseils, IA_SIMULEE, obtenirRecommandations } from '@/api/ia'
import type { AssistantProfil, RecommandationOffre, TypeConseil } from '@/types'
import { fourchetteSalaire, LIBELLES_CONTRAT } from '@/utils/offres'
import { computed, nextTick, ref } from 'vue'
import { RouterLink } from 'vue-router'

// Recommandations d'offres (M9) et conseils pour le profil (M10).
// L'assistance IA est facultative : elle demande un accord distinct (FAQ RGPD, AM9).
// Le candidat ne voit jamais de score chiffré, seulement les compétences en commun.

const CLE_ACCORD = 'consentementIa'
function lireAccord(): boolean {
  try {
    return localStorage.getItem(CLE_ACCORD) === 'oui'
  } catch {
    return false
  }
}
const accord = ref(lireAccord())
const caseCochee = ref(false)

function activer() {
  if (!caseCochee.value) return
  accord.value = true
  try {
    localStorage.setItem(CLE_ACCORD, 'oui')
  } catch {
    // Stockage indisponible : l'accord vaut pour cette visite.
  }
  void chargerRecommandations()
}

function retirerAccord() {
  accord.value = false
  caseCochee.value = false
  recommandations.value = []
  conseils.value = null
  try {
    localStorage.removeItem(CLE_ACCORD)
  } catch {
    // rien à faire
  }
}

// --- Recommandations (M9) ---
const recommandations = ref<RecommandationOffre[]>([])
const etatReco = ref<'repos' | 'chargement' | 'erreur'>('repos')

async function chargerRecommandations() {
  etatReco.value = 'chargement'
  try {
    recommandations.value = await obtenirRecommandations(5)
    etatReco.value = 'repos'
  } catch {
    etatReco.value = 'erreur'
  }
}
if (accord.value) void chargerRecommandations()

// --- Conseils pour une offre (M10) ---
const conseils = ref<AssistantProfil | null>(null)
const etatConseils = ref<'repos' | 'chargement' | 'erreur'>('repos')
const offreChoisie = ref<string | null>(null)
const lettre = ref('')
const copie = ref<'repos' | 'ok' | 'echec'>('repos')
const sectionConseils = ref<HTMLElement | null>(null)

async function ameliorer(offreId: string) {
  offreChoisie.value = offreId
  etatConseils.value = 'chargement'
  copie.value = 'repos'
  await nextTick()
  sectionConseils.value?.focus()
  try {
    conseils.value = await demanderConseils(offreId)
    lettre.value = conseils.value.brouillonLettre ?? ''
    etatConseils.value = 'repos'
  } catch {
    etatConseils.value = 'erreur'
  }
}

async function copierLettre() {
  try {
    await navigator.clipboard.writeText(lettre.value)
    copie.value = 'ok'
  } catch {
    copie.value = 'echec'
  }
}

const ICONES: Record<TypeConseil, string> = {
  COMPETENCE: 'pi pi-star',
  EXPERIENCE: 'pi pi-briefcase',
  LETTRE: 'pi pi-pencil',
}

// Tout ce qui s'affiche est préparé ici : aucun calcul dans le template.
const cartes = computed(() =>
  recommandations.value.map((r) => ({
    id: r.offre.id,
    titre: r.offre.titre,
    infos: [r.offre.lieu, LIBELLES_CONTRAT[r.offre.typeContrat], fourchetteSalaire(r.offre)].filter(Boolean).join(', '),
    raison: r.raison,
    communes: r.competencesCommunes,
    aAcquerir: r.competencesAAcquerir,
    // Les offres d'exemple n'existent pas en base : on renvoie alors vers la liste.
    lien: IA_SIMULEE ? { name: 'offres' } : { name: 'offre-detail', params: { id: r.offre.id } },
    choisie: r.offre.id === offreChoisie.value,
    ameliorer: () => ameliorer(r.offre.id),
  })),
)
const listeConseils = computed(() =>
  (conseils.value?.conseils ?? []).map((c, i) => ({ cle: `${i}-${c.titre}`, ...c, icone: ICONES[c.type] })),
)
const chargementReco = computed(() => etatReco.value === 'chargement')
const erreurReco = computed(() => etatReco.value === 'erreur')
const aucuneReco = computed(() => etatReco.value === 'repos' && recommandations.value.length === 0)
const conseilsVisibles = computed(() => offreChoisie.value !== null)
const chargementConseils = computed(() => etatConseils.value === 'chargement')
const erreurConseils = computed(() => etatConseils.value === 'erreur')
const conseilsPrets = computed(() => etatConseils.value === 'repos' && conseils.value !== null)
const titreConseils = computed(() => (conseils.value ? `Conseils pour « ${conseils.value.offreTitre} »` : 'Conseils'))
const aUneLettre = computed(() => lettre.value.length > 0)
const messageCopie = computed(() =>
  copie.value === 'ok' ? 'Lettre copiée.' : copie.value === 'echec' ? 'Copie impossible : sélectionnez le texte.' : '',
)
const relancerConseils = () => offreChoisie.value && ameliorer(offreChoisie.value)
</script>

<template>
  <section class="page conseils">
    <h1>Offres et conseils pour vous</h1>
    <p class="intro">À partir de votre CV, l’assistance vous propose des offres et des pistes pour renforcer votre candidature.</p>

    <p v-if="IA_SIMULEE" class="exemple" role="note">
      <i class="pi pi-info-circle" aria-hidden="true" /> Données d’exemple : le service de recommandation n’est pas encore branché.
    </p>

    <section v-if="!accord" class="accord" aria-labelledby="titre-accord">
      <h2 id="titre-accord">Activer l’assistance IA</h2>
      <p>
        Elle est facultative. Si vous ne l’activez pas, vos candidatures sont traitées de la même façon.
        <RouterLink :to="{ name: 'rgpd' }">En savoir plus sur vos données</RouterLink>
      </p>
      <label class="case">
        <input v-model="caseCochee" type="checkbox" />
        <span>
          J’accepte que les informations professionnelles nécessaires extraites de mon CV soient analysées par un
          service d’intelligence artificielle afin de m’aider à identifier les offres et à améliorer mon profil. Je peux
          refuser ou retirer cet accord sans que ma candidature soit pénalisée.
        </span>
      </label>
      <div class="actions">
        <button type="button" class="principal" :disabled="!caseCochee" @click="activer">Activer l’assistance</button>
        <RouterLink :to="{ name: 'offres' }" class="secondaire">Voir toutes les offres</RouterLink>
      </div>
    </section>

    <template v-else>
      <section aria-labelledby="titre-reco">
        <div class="entete">
          <h2 id="titre-reco">Offres qui vous correspondent</h2>
          <button type="button" class="lien" @click="retirerAccord">Retirer mon accord</button>
        </div>

        <p v-if="chargementReco" class="neutre" role="status">Recherche des offres…</p>
        <p v-else-if="erreurReco" class="alerte" role="alert">
          Les recommandations n’ont pas pu être chargées.
          <button type="button" class="lien" @click="chargerRecommandations">Réessayer</button>
        </p>
        <p v-else-if="aucuneReco" class="neutre">
          Aucune offre ne correspond pour l’instant à votre CV.
          <RouterLink :to="{ name: 'offres' }">Voir toutes les offres</RouterLink>
        </p>

        <ul v-else class="cartes">
          <li v-for="c in cartes" :key="c.id" class="carte" :class="{ choisie: c.choisie }">
            <h3>{{ c.titre }}</h3>
            <p class="infos">{{ c.infos }}</p>
            <p class="raison">{{ c.raison }}</p>
            <ul class="puces" aria-label="Compétences de l’offre">
              <li v-for="x in c.communes" :key="`c-${x}`" class="commune"><i class="pi pi-check" aria-hidden="true" />{{ x }}<span class="visuellement-cache"> (dans votre CV)</span></li>
              <li v-for="x in c.aAcquerir" :key="`a-${x}`" class="a-acquerir">{{ x }}<span class="visuellement-cache"> (à mettre en avant)</span></li>
            </ul>
            <div class="actions">
              <RouterLink :to="c.lien" class="secondaire">Voir l’offre</RouterLink>
              <button type="button" class="principal" @click="c.ameliorer">Améliorer ma candidature</button>
            </div>
          </li>
        </ul>
      </section>

      <section v-if="conseilsVisibles" ref="sectionConseils" class="bloc-conseils" tabindex="-1" aria-labelledby="titre-conseils">
        <h2 id="titre-conseils">{{ titreConseils }}</h2>
        <p v-if="chargementConseils" class="neutre" role="status">Préparation des conseils…</p>
        <p v-else-if="erreurConseils" class="alerte" role="alert">
          Les conseils n’ont pas pu être préparés.
          <button type="button" class="lien" @click="relancerConseils">Réessayer</button>
        </p>
        <template v-else-if="conseilsPrets">
          <ul class="liste-conseils">
            <li v-for="c in listeConseils" :key="c.cle">
              <span class="icone"><i :class="c.icone" aria-hidden="true" /></span>
              <span><strong>{{ c.titre }}</strong><span>{{ c.detail }}</span></span>
            </li>
          </ul>
          <div v-if="aUneLettre" class="lettre">
            <label for="brouillon-lettre">Proposition de lettre de motivation</label>
            <textarea id="brouillon-lettre" v-model="lettre" rows="10" />
            <div class="actions">
              <button type="button" class="secondaire" @click="copierLettre">Copier la lettre</button>
              <span class="neutre" role="status">{{ messageCopie }}</span>
            </div>
          </div>
          <p class="note">Propositions générées automatiquement : relisez-les et gardez seulement ce qui est vrai pour vous.</p>
        </template>
      </section>
    </template>
  </section>
</template>

<style scoped>
.conseils {
  display: flex;
  flex-direction: column;
  gap: 20px;
}
.intro {
  margin: -12px 0 0;
  color: #4a6166;
}
h2 {
  margin: 0;
  font-size: 1.2rem;
}
.exemple {
  margin: 0;
  padding: 10px 14px;
  border-radius: 8px;
  background: #fdf0cf;
  color: #5a4100;
  font-size: 0.9rem;
  display: flex;
  gap: 8px;
  align-items: center;
}
.accord,
.bloc-conseils {
  background: #fff;
  border: 1px solid var(--p-trait-leger);
  border-radius: var(--p-rayon-surface);
  box-shadow: var(--p-ombre);
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  outline: none;
}
.accord p {
  margin: 0;
  color: #4a6166;
}
.case {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  line-height: 1.45;
}
.case input {
  width: 20px;
  height: 20px;
  margin: 2px 0 0;
  flex: none;
  accent-color: #0b5c63;
}
.entete {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}
.cartes {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 14px;
}
.carte {
  background: #fff;
  border: 1px solid var(--p-trait-leger);
  border-radius: var(--p-rayon-surface);
  box-shadow: var(--p-ombre);
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.carte.choisie {
  border: 2px solid #0b5c63;
}
h3 {
  margin: 0;
  font-size: 1.05rem;
}
.infos,
.raison {
  margin: 0;
  font-size: 0.9rem;
  color: #4a6166;
}
.raison {
  color: #10262b;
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
}
.commune {
  background: #ddf0e3;
  color: #1e6b42;
}
.a-acquerir {
  border: 1px dashed #8aa3a3;
  color: #4a6166;
}
.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
  margin-top: auto;
}
.principal,
.secondaire {
  min-height: 44px;
  padding: 0 16px;
  border-radius: 10px;
  font: inherit;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  cursor: pointer;
  text-decoration: none;
}
.principal {
  background: #0b5c63;
  color: #fff;
  border: 1px solid #0b5c63;
}
.principal:disabled {
  background: #d5dfdd;
  border-color: #d5dfdd;
  color: #4a6166;
  cursor: not-allowed;
}
.secondaire {
  background: #fff;
  color: #0b5c63;
  border: 1px solid #8fb3b4;
}
.lien {
  border: 0;
  background: none;
  padding: 4px 0;
  min-height: 36px;
  color: #0b5c63;
  font: inherit;
  font-weight: 600;
  text-decoration: underline;
  cursor: pointer;
}
:is(.principal, .secondaire, .lien):focus-visible {
  outline: 3px solid #0b5c63;
  outline-offset: 2px;
}
.liste-conseils {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.liste-conseils li {
  display: flex;
  gap: 12px;
}
.liste-conseils li > span:last-child {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.liste-conseils li span span {
  color: #4a6166;
}
.icone {
  flex: none;
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: #dcedec;
  color: #0a4a50;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.lettre {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.lettre label {
  font-weight: 600;
}
textarea {
  width: 100%;
  border: 1px solid #8aa3a3;
  border-radius: 10px;
  padding: 12px;
  font: inherit;
  font-size: 16px;
  line-height: 1.5;
  resize: vertical;
}
.neutre,
.note {
  margin: 0;
  color: #4a6166;
}
.note {
  font-size: 0.85rem;
}
.alerte {
  margin: 0;
  color: #8e2e1b;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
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
