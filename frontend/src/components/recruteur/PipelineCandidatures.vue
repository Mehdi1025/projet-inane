<script setup lang="ts">
import CommentairesCandidature from '@/components/recruteur/CommentairesCandidature.vue'
import type { Candidature, StatutCandidature } from '@/types'
import { LIBELLES_STATUT_CANDIDATURE, TRANSITIONS_STATUT_CANDIDATURE } from '@/utils/candidatures'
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
        'colonne-finale': statut === 'ACCEPTEE' || statut === 'REJETEE',
      },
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
          recue: `Reçue le ${dateCourte.format(new Date(c.createdAt))}`,
          tests: c.scoreTests == null ? '' : `Tests : ${c.scoreTests} / 100`,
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
      Glissez une carte vers l’étape suivante, ou utilisez son menu « Déplacer ». Les étapes
      impossibles depuis la carte sont grisées pendant le glisser.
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
        <h2>
          {{ col.titre }} <span class="nombre">{{ col.nombre }}</span>
        </h2>
        <p v-if="col.nombre === 0" class="colonne-vide">Aucune candidature</p>
        <ul class="cartes">
          <li
            v-for="carte in col.cartes"
            :key="carte.id"
            class="carte"
            :class="{ 'carte-glissee': carte.enGlisse, 'carte-occupee': carte.occupee }"
            :draggable="carte.mobile && !carte.occupee"
            @dragstart="carte.debut"
            @dragend="finGlisser"
          >
            <p class="nom">
              <i v-if="carte.mobile" class="pi pi-bars poignee" aria-hidden="true" />
              {{ carte.nom }}
            </p>
            <p class="discret">{{ carte.email }}</p>
            <p class="discret">{{ carte.recue }}</p>
            <p v-if="carte.tests" class="discret">{{ carte.tests }}</p>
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
  gap: 12px;
}
.aide {
  margin: 0;
  font-size: 14px;
  color: #4a6166;
}
.pipeline {
  display: grid;
  grid-template-columns: repeat(5, minmax(168px, 1fr));
  gap: 12px;
  overflow-x: auto;
  padding-bottom: 8px;
  scroll-snap-type: x proximity;
}
.colonne {
  scroll-snap-align: start;
  background: #eef3f2;
  border: 2px solid transparent;
  border-radius: 12px;
  padding: 12px;
  min-height: 220px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  transition:
    border-color 0.15s,
    background-color 0.15s,
    opacity 0.15s;
}
.colonne-finale {
  background: #f3f4f3;
}
.colonne-cible {
  border-style: dashed;
  border-color: #3d8a86;
}
.colonne-survol {
  background: #dcedec;
  border-style: solid;
}
.colonne-interdite {
  opacity: 0.45;
}
h2 {
  margin: 0;
  font-size: 0.95rem;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.nombre {
  font-size: 13px;
  font-weight: 700;
  min-width: 26px;
  text-align: center;
  padding: 2px 8px;
  border-radius: 10px;
  background: #fff;
  color: #3d5459;
}
.colonne-vide {
  margin: 0;
  font-size: 13px;
  color: #6b7f82;
}
.cartes {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.carte {
  display: flex;
  flex-direction: column;
  gap: 2px;
  background: #fff;
  border: 1px solid #d3dedc;
  border-radius: 10px;
  padding: 10px 12px;
}
.carte[draggable='true'] {
  cursor: grab;
}
.carte-glissee {
  opacity: 0.5;
}
.carte-occupee {
  opacity: 0.6;
}
.nom {
  margin: 0 0 2px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 6px;
  overflow-wrap: anywhere;
}
.poignee {
  font-size: 12px;
  color: #8aa09f;
}
.discret {
  margin: 0;
  font-size: 13px;
  color: #4a6166;
  overflow-wrap: anywhere;
}
.deplacer select {
  margin-top: 8px;
  width: 100%;
  min-height: 40px;
  font: inherit;
  font-size: 14px;
  padding: 0 8px;
  border: 1px solid #94a3b8;
  border-radius: 8px;
  background: #fff;
}
.deplacer select:focus-visible {
  outline: 3px solid #0b5c63;
  outline-offset: 1px;
}
.visuellement-cache {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
  white-space: nowrap;
}
@media (prefers-reduced-motion: reduce) {
  .colonne {
    transition: none;
  }
}
</style>
