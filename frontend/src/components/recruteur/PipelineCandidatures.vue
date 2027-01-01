<script setup lang="ts">
import CommentairesCandidature from '@/components/recruteur/CommentairesCandidature.vue'
import type { Candidature, StatutCandidature } from '@/types'
import { LIBELLES_STATUT_CANDIDATURE, TRANSITIONS_STATUT_CANDIDATURE } from '@/utils/candidatures'
import { depuis } from '@/utils/dates'
import { computed, ref } from 'vue'

// F7 — pipeline : une colonne par étape. On fait avancer une carte en la glissant
// vers une autre colonne, ou (clavier, tactile) avec le menu « Déplacer vers » de la carte.
// Seules les transitions autorisées par le back (TRANSITIONS_STATUT_CANDIDATURE) sont proposées.

const props = defineProps<{ candidatures: Candidature[]; actionId: string | null }>()
const emit = defineEmits<{ changer: [candidature: Candidature, statut: StatutCandidature] }>()

const COLONNES: StatutCandidature[] = ['RECUE', 'EN_COURS', 'ENTRETIEN', 'ACCEPTEE', 'REJETEE']

const glissee = ref<Candidature | null>(null)
const survol = ref<StatutCandidature | null>(null)

const cibles = (c: Candidature) => TRANSITIONS_STATUT_CANDIDATURE[c.statut] ?? []
const dateCourte = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'short' })

function debutGlisser(ev: DragEvent, c: Candidature) {
  glissee.value = c
  ev.dataTransfer?.setData('text/plain', c.id)
  if (ev.dataTransfer) ev.dataTransfer.effectAllowed = 'move'
}
function finGlisser() {
  glissee.value = null
  survol.value = null
}
function survoler(ev: DragEvent, statut: StatutCandidature) {
  if (!glissee.value || !cibles(glissee.value).includes(statut)) return
  ev.preventDefault() // autorise le dépôt
  survol.value = statut
}
function deposer(statut: StatutCandidature) {
  const c = glissee.value
  finGlisser()
  if (c && cibles(c).includes(statut)) emit('changer', c, statut)
}
function choisir(ev: Event, c: Candidature) {
  const select = ev.target as HTMLSelectElement
  const statut = select.value as StatutCandidature
  select.value = ''
  if (statut) emit('changer', c, statut)
}

const retirees = computed(() => props.candidatures.filter((c) => c.statut === 'RETIREE').length)
const noteRetirees = computed(() =>
  retirees.value === 0 ? '' : `${retirees.value} candidature${retirees.value > 1 ? 's' : ''} retirée${retirees.value > 1 ? 's' : ''} par le candidat, non affichée${retirees.value > 1 ? 's' : ''}.`,
)

const colonnes = computed(() =>
  COLONNES.map((statut) => {
    const cartes = props.candidatures.filter((c) => c.statut === statut)
    const cible = glissee.value !== null && cibles(glissee.value).includes(statut)
    return {
      statut,
      titre: LIBELLES_STATUT_CANDIDATURE[statut],
      nombre: cartes.length,
      classes: {
        'colonne-cible': cible,
        'colonne-survol': survol.value === statut,
        'colonne-interdite': glissee.value !== null && !cible && glissee.value.statut !== statut,
      },
      classeBarre: `barre-${statut.toLowerCase()}`,
      survoler: (ev: DragEvent) => survoler(ev, statut),
      deposer: () => deposer(statut),
      quitter: () => {
        if (survol.value === statut) survol.value = null
      },
      cartes: cartes.map((c) => {
        const options = cibles(c).map((s) => ({ valeur: s, libelle: LIBELLES_STATUT_CANDIDATURE[s] }))
        return {
          id: c.id,
          candidature: c,
          nom: c.candidatNom,
          email: c.candidatEmail,
          recue: depuis(c.createdAt),
          recueLe: `Reçue le ${dateCourte.format(new Date(c.createdAt))}`,
          initiales: c.candidatNom.split(' ').map((m) => m.charAt(0)).join('').slice(0, 2).toUpperCase(),
          profil: c.scoreCv?.score != null ? `${c.scoreCv.score} %` : '—',
          tests: c.scoreTests == null ? 'À envoyer' : `${c.scoreTests} / 100`,
          mobile: options.length > 0,
          options,
          occupee: props.actionId === c.id,
          enGlisse: glissee.value?.id === c.id,
          libelleMenu: `Déplacer ${c.candidatNom} vers`,
          debut: (ev: DragEvent) => debutGlisser(ev, c),
          choisir: (ev: Event) => choisir(ev, c),
        }
      }),
    }
  }),
)
</script>

<template>
  <div class="pipeline-bloc">
    <p class="aide">
      Glissez une carte vers l’étape suivante, ou utilisez son menu « Déplacer ». Pendant le glisser, les étapes impossibles sont grisées.
    </p>
    <div class="pipeline">
      <section
        v-for="col in colonnes"
        :key="col.statut"
        class="colonne"
        :class="col.classes"
        :aria-label="`${col.titre}, ${col.nombre}`"
        @dragover="col.survoler"
        @dragleave="col.quitter"
        @drop.prevent="col.deposer"
      >
        <span class="barre-col" :class="col.classeBarre" aria-hidden="true" />
        <h2>
          {{ col.titre }} <span class="nombre">{{ col.nombre }}</span>
        </h2>
        <p v-if="col.nombre === 0" class="colonne-vide">Aucune candidature</p>
        <ul class="cartes">
          <li
            v-for="carte in col.cartes"
            :key="carte.id"
            class="carte"
            :class="{ 'carte-glissee': carte.enGlisse, 'carte-occupee': carte.occupee, 'carte-mobile': carte.mobile }"
            :draggable="carte.mobile && !carte.occupee"
            @dragstart="carte.debut"
            @dragend="finGlisser"
          >
            <div class="carte-tete">
              <span class="avatar" aria-hidden="true">{{ carte.initiales }}</span>
              <div class="qui">
                <p class="nom">{{ carte.nom }}</p>
                <p class="discret" :title="carte.recueLe">{{ carte.recue }}</p>
              </div>
            </div>
            <dl class="chiffres">
              <div><dt>Profil</dt><dd>{{ carte.profil }}</dd></div>
              <div><dt>Test</dt><dd>{{ carte.tests }}</dd></div>
            </dl>
            <label v-if="carte.mobile" class="deplacer">
              <span class="visuellement-cache">{{ carte.libelleMenu }}</span>
              <select :disabled="carte.occupee" @change="carte.choisir">
                <option value="">Déplacer…</option>
                <option v-for="o in carte.options" :key="o.valeur" :value="o.valeur">{{ o.libelle }}</option>
              </select>
            </label>
            <CommentairesCandidature :candidature="carte.candidature" compact />
          </li>
        </ul>
      </section>
    </div>
    <p v-if="noteRetirees" class="aide">{{ noteRetirees }}</p>
  </div>
</template>

<style scoped>
.pipeline-bloc {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.aide {
  margin: 0;
  font-size: 15px;
  color: var(--p-texte-doux);
}
.pipeline {
  /* relative : les libellés masqués (absolus) restent dans la zone qui défile */
  position: relative;
  display: grid;
  grid-template-columns: repeat(5, minmax(200px, 1fr));
  gap: 16px;
  overflow-x: auto;
  padding: 4px 2px 12px;
  scroll-snap-type: x proximity;
}
.colonne {
  scroll-snap-align: start;
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 240px;
  padding: 0 0 8px;
  border-radius: var(--p-rayon);
  transition:
    background-color 0.15s,
    opacity 0.15s;
}
.barre-col {
  height: 5px;
  border-radius: 3px;
  background: #8aa3a3;
}
.barre-en_cours {
  background: #4f9aa0;
}
.barre-entretien {
  background: var(--p-petrole);
}
.barre-acceptee {
  background: var(--p-vert);
}
.barre-rejetee {
  background: var(--p-brique);
}
.colonne-cible {
  background: #e6f0ef;
  outline: 2px dashed #3d8a86;
  outline-offset: 4px;
}
.colonne-survol {
  background: #dcedec;
  outline-style: solid;
}
.colonne-interdite {
  opacity: 0.45;
}
h2 {
  margin: 0;
  font-size: 18px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.nombre {
  font: 600 15px var(--p-police);
  color: var(--p-texte-doux);
  font-variant-numeric: tabular-nums;
}
.colonne-vide {
  margin: 0;
  padding: 16px;
  border: 1px dashed #c9dedd;
  border-radius: var(--p-rayon);
  font-size: 14px;
  color: var(--p-texte-doux);
  text-align: center;
}
.cartes {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.carte {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px;
  background: #fff;
  border: 1px solid var(--p-trait-leger);
  border-radius: var(--p-rayon-surface);
  box-shadow: var(--p-ombre);
}
.carte-mobile {
  cursor: grab;
}
.carte-mobile:active {
  cursor: grabbing;
}
.carte-glissee {
  opacity: 0.5;
}
.carte-occupee {
  opacity: 0.6;
}
.carte-tete {
  display: flex;
  align-items: center;
  gap: 12px;
}
.avatar {
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--p-teinte);
  color: var(--p-petrole);
  font: 650 14px var(--p-police-titre);
}
.qui {
  min-width: 0;
}
.nom {
  margin: 0;
  font-weight: 650;
  font-size: 16px;
  overflow-wrap: anywhere;
}
.discret {
  margin: 0;
  font-size: 14px;
  color: var(--p-texte-doux);
}
.chiffres {
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.chiffres div {
  display: flex;
  justify-content: space-between;
  gap: 8px;
}
.chiffres dt {
  color: var(--p-texte-doux);
}
.chiffres dd {
  margin: 0;
  font-weight: 650;
  font-variant-numeric: tabular-nums;
}
.deplacer select {
  width: 100%;
  min-height: 40px;
  padding: 0 10px;
  border: 1px solid var(--p-champ);
  border-radius: var(--p-rayon);
  background: #fff;
  font: 500 14px var(--p-police);
  color: var(--p-texte);
}
</style>
