<script setup lang="ts">
import { listerDossiersOnboarding } from '@/api/onboarding'
import ModeleEtapes from '@/components/onboarding/ModeleEtapes.vue'
import { useAuthStore } from '@/stores/auth'
import type { DossierOnboarding } from '@/types'
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'

// F8 — liste des dossiers d'onboarding.
// RH : tous les dossiers + le modèle de parcours. Recruteur : les dossiers dont il est le mentor.
const auth = useAuthStore()
const estRh = computed(() => auth.utilisateur?.role === 'RH')
const routeDetail = computed(() => (estRh.value ? 'onboarding-dossier-rh' : 'onboarding-dossier-mentor'))

const dossiers = ref<DossierOnboarding[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')
const filtre = ref<'EN_COURS' | 'TERMINE'>('EN_COURS')

async function charger() {
  etat.value = 'chargement'
  try {
    dossiers.value = await listerDossiersOnboarding()
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
}
onMounted(charger)

const dateCourte = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'long' })
const compte = (s: 'EN_COURS' | 'TERMINE') => dossiers.value.filter((d) => d.statut === s).length
const onglets = computed(() =>
  (['EN_COURS', 'TERMINE'] as const).map((s) => ({
    valeur: s,
    libelle: `${s === 'EN_COURS' ? 'En cours' : 'Terminés'} (${compte(s)})`,
    actif: filtre.value === s,
    choisir: () => (filtre.value = s),
  })),
)
const lignes = computed(() =>
  dossiers.value
    .filter((d) => d.statut === filtre.value)
    .map((d) => {
      const aVerifier = d.documents.filter((doc) => doc.statut === 'DEPOSE').length
      return {
        id: d.id,
        nom: d.employeNom,
        poste: d.poste,
        progression: d.progression,
        largeur: `${d.progression}%`,
        arrivee: d.dateArrivee ? `Arrivée le ${dateCourte.format(new Date(`${d.dateArrivee}T12:00:00`))}` : 'Date d’arrivée à fixer',
        mentor: d.mentorNom ? `Mentor : ${d.mentorNom}` : 'Mentor à désigner',
        alerte: !d.mentorNom || !d.dateArrivee,
        aVerifier: aVerifier > 0 ? `${aVerifier} document${aVerifier > 1 ? 's' : ''} à vérifier` : '',
        lien: { name: routeDetail.value, params: { id: d.id } },
        etiquette: `Ouvrir le dossier de ${d.employeNom}, ${d.progression} %`,
      }
    }),
)
const titre = computed(() => (estRh.value ? 'Onboardings' : 'Mes intégrations'))
const intro = computed(() =>
  estRh.value
    ? 'Un dossier est créé à chaque candidature acceptée. Suivez le parcours, les documents et le mentor de chaque nouvel arrivant.'
    : 'Les nouveaux arrivants dont vous êtes le mentor. Cochez les étapes au fur et à mesure.',
)
const texteVide = computed(() =>
  filtre.value === 'TERMINE'
    ? 'Aucun dossier terminé pour l’instant.'
    : estRh.value
      ? 'Aucune intégration en cours. Un dossier apparaîtra ici dès qu’une candidature sera acceptée.'
      : 'Vous n’êtes mentor d’aucune intégration en cours.',
)
</script>

<template>
  <section class="page onboardings">
    <div>
      <h1>{{ titre }}</h1>
      <p class="intro">{{ intro }}</p>
    </div>

    <p v-if="etat === 'chargement'" role="status">Chargement des dossiers…</p>
    <p v-else-if="etat === 'erreur'" class="alerte" role="alert">
      Les dossiers n’ont pas pu être chargés.
      <button type="button" class="lien-texte" @click="charger">Réessayer</button>
    </p>

    <template v-else>
      <div class="onglets" role="group" aria-label="Filtrer les dossiers">
        <button v-for="o in onglets" :key="o.valeur" type="button" :aria-pressed="o.actif" @click="o.choisir">{{ o.libelle }}</button>
      </div>

      <p v-if="lignes.length === 0" class="vide">{{ texteVide }}</p>
      <ul v-else class="dossiers">
        <li v-for="l in lignes" :key="l.id">
          <RouterLink :to="l.lien" class="carte-dossier" :aria-label="l.etiquette">
            <span class="haut">
              <span>
                <span class="nom">{{ l.nom }}</span>
                <span class="discret">{{ l.poste }}</span>
              </span>
              <span class="pourcent">{{ l.progression }} %</span>
            </span>
            <span class="jauge-liste" aria-hidden="true"><span :style="{ width: l.largeur }" /></span>
            <span class="meta" :class="{ 'meta-alerte': l.alerte }">{{ l.arrivee }} · {{ l.mentor }}</span>
            <span v-if="l.aVerifier" class="a-verifier">{{ l.aVerifier }}</span>
          </RouterLink>
        </li>
      </ul>
    </template>

    <ModeleEtapes v-if="estRh" />
  </section>
</template>

<style scoped>
.onboardings {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
h1 {
  margin: 0;
}
.intro {
  margin: 4px 0 0;
  color: #4a6166;
  max-width: 68ch;
}
.alerte {
  color: #8e2e1b;
}
.lien-texte {
  border: 0;
  background: none;
  padding: 0;
  font: inherit;
  color: inherit;
  text-decoration: underline;
  cursor: pointer;
}
.onglets {
  display: flex;
  gap: 8px;
}
.onglets button {
  min-height: 40px;
  padding: 0 14px;
  border-radius: 20px;
  border: 1px solid #b9cbc9;
  background: #fff;
  font: inherit;
  font-weight: 600;
  font-size: 14px;
  cursor: pointer;
}
.onglets button[aria-pressed='true'] {
  background: #0b5c63;
  border-color: #0b5c63;
  color: #fff;
}
.onglets button:focus-visible,
.carte-dossier:focus-visible {
  outline: 3px solid #0b5c63;
  outline-offset: 2px;
}
.vide {
  margin: 0;
  padding: 20px;
  border: 1px dashed #b9cbc9;
  border-radius: 12px;
  background: #fff;
  color: #4a6166;
}
.dossiers {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 12px;
}
.carte-dossier {
  display: flex;
  flex-direction: column;
  gap: 8px;
  height: 100%;
  box-sizing: border-box;
  padding: 16px 18px;
  background: #fff;
  border: 1px solid var(--p-trait-leger);
  border-radius: var(--p-rayon-surface);
  box-shadow: var(--p-ombre);
  color: inherit;
  transition: border-color 0.15s;
}
.carte-dossier:hover {
  border-color: #0b5c63;
}
.haut {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}
.haut > span:first-child {
  display: flex;
  flex-direction: column;
}
.nom {
  font-weight: 700;
}
.discret {
  font-size: 14px;
  color: #4a6166;
}
.pourcent {
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.jauge-liste {
  height: 6px;
  border-radius: 3px;
  background: #e1e9e8;
  overflow: hidden;
}
.jauge-liste span {
  display: block;
  height: 100%;
  background: #0b5c63;
}
.meta {
  font-size: 13px;
  color: #4a6166;
}
.meta-alerte {
  color: #7a4a05;
}
.a-verifier {
  align-self: flex-start;
  font-size: 12px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 6px;
  background: #fdf0d5;
  color: #7a4a05;
}
@media (prefers-reduced-motion: reduce) {
  .carte-dossier {
    transition: none;
  }
}
</style>
