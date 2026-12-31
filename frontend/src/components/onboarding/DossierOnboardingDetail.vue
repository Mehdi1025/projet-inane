<script setup lang="ts">
import {
  assignerMentor,
  changerEtapeOnboarding,
  definirDateArrivee,
  demanderDocument,
  fichierDocumentOnboarding,
  refuserDocument,
  terminerDossier,
  validerDocument,
} from '@/api/onboarding'
import { listerUtilisateurs } from '@/api/utilisateur'
import type { DocumentOnboarding, DossierOnboarding, Utilisateur } from '@/types'
import { messageErreur } from '@/utils/erreurs'
import { avecDocument, avecEtape, blocagesCloture, LIBELLES_STATUT_DOCUMENT } from '@/utils/onboarding'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import Message from 'primevue/message'
import { computed, onMounted, ref, watch } from 'vue'

// F8 — suivi d'un dossier d'onboarding.
// RH : tout (mentor, date d'arrivée, documents, clôture). Mentor : coche les étapes, consulte les documents.
const props = defineProps<{ dossier: DossierOnboarding; estRh: boolean }>()
const emit = defineEmits<{ 'mise-a-jour': [dossier: DossierOnboarding] }>()

const erreur = ref<string | null>(null)
const annonce = ref('')
const occupe = ref<string | null>(null) // id de l'élément en cours d'enregistrement

function publier(d: DossierOnboarding, message: string) {
  emit('mise-a-jour', d)
  annonce.value = message
}
async function action(cle: string, travail: () => Promise<void>, parDefaut: string) {
  occupe.value = cle
  erreur.value = null
  try {
    await travail()
  } catch (e) {
    erreur.value = messageErreur(e, parDefaut)
  } finally {
    occupe.value = null
  }
}

const termine = computed(() => props.dossier.statut === 'TERMINE')

// --- Organisation (RH) ---
const mentors = ref<Utilisateur[]>([])
const mentorChoisi = ref<string>('')
const dateChoisie = ref<string>('')
watch(
  () => props.dossier,
  (d) => {
    mentorChoisi.value = d.mentorId ?? ''
    dateChoisie.value = d.dateArrivee ?? ''
  },
  { immediate: true },
)
onMounted(async () => {
  if (!props.estRh) return
  try {
    mentors.value = (await listerUtilisateurs()).filter((u) => u.actif && (u.role === 'RH' || u.role === 'RECRUTEUR'))
  } catch {
    mentors.value = []
  }
})
const optionsMentor = computed(() => mentors.value.map((u) => ({ id: u.id, libelle: `${u.prenom} ${u.nom} (${u.role === 'RH' ? 'RH' : 'recruteur'})` })))
const mentorModifie = computed(() => mentorChoisi.value !== '' && mentorChoisi.value !== (props.dossier.mentorId ?? ''))
const dateModifiee = computed(() => dateChoisie.value !== '' && dateChoisie.value !== (props.dossier.dateArrivee ?? ''))
const enregistrerMentor = () =>
  action('mentor', async () => publier(await assignerMentor(props.dossier.id, mentorChoisi.value), 'Mentor enregistré.'), 'Le mentor n’a pas pu être enregistré.')
const enregistrerDate = () =>
  action('date', async () => publier(await definirDateArrivee(props.dossier.id, dateChoisie.value), 'Date d’arrivée enregistrée.'), 'La date n’a pas pu être enregistrée.')

const dateLongue = new Intl.DateTimeFormat('fr-FR', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })
const dateArriveeTexte = computed(() => (props.dossier.dateArrivee ? dateLongue.format(new Date(`${props.dossier.dateArrivee}T12:00:00`)) : 'Pas encore fixée'))

// --- Étapes ---
const etapes = computed(() =>
  [...props.dossier.etapes]
    .sort((a, b) => a.ordre - b.ordre)
    .map((e) => ({
      ...e,
      idCase: `etape-${e.id}`,
      occupee: occupe.value === e.id,
      basculer: () =>
        action(
          e.id,
          async () => {
            const maj = await changerEtapeOnboarding(e.id, !e.terminee)
            publier(avecEtape(props.dossier, maj), maj.terminee ? `Étape « ${e.libelle} » terminée.` : `Étape « ${e.libelle} » rouverte.`)
          },
          'L’étape n’a pas pu être mise à jour.',
        ),
    })),
)
const peutCocher = computed(() => !termine.value)

// --- Documents ---
const refusEnCours = ref<DocumentOnboarding | null>(null)
const motifRefus = ref('')
const refusVisible = computed({
  get: () => refusEnCours.value !== null,
  set: (v: boolean) => {
    if (!v) refusEnCours.value = null
  },
})
const motifVide = computed(() => motifRefus.value.trim().length === 0)
async function confirmerRefus() {
  const doc = refusEnCours.value
  if (!doc || motifVide.value) return
  await action(
    doc.id,
    async () => {
      publier(avecDocument(props.dossier, await refuserDocument(doc.id, motifRefus.value.trim())), `Document « ${doc.libelle} » refusé.`)
      refusEnCours.value = null
    },
    'Le refus n’a pas pu être enregistré.',
  )
}

async function ouvrirPdf(doc: DocumentOnboarding) {
  // La fenêtre est ouverte tout de suite (sinon le navigateur la bloque), puis reçoit le PDF.
  const fenetre = window.open('', '_blank')
  await action(
    doc.id,
    async () => {
      const url = URL.createObjectURL(await fichierDocumentOnboarding(doc.id))
      if (fenetre) fenetre.location.href = url
      else window.location.assign(url)
      setTimeout(() => URL.revokeObjectURL(url), 60_000)
    },
    'Le document n’a pas pu être ouvert.',
  )
  if (erreur.value) fenetre?.close()
}

const documents = computed(() =>
  props.dossier.documents.map((d) => ({
    id: d.id,
    libelle: d.libelle,
    statut: LIBELLES_STATUT_DOCUMENT[d.statut],
    classe: `doc-${d.statut.toLowerCase()}`,
    detail:
      d.statut === 'VALIDE' && d.validePar
        ? `Validé par ${d.validePar}`
        : d.statut === 'REFUSE' && d.commentaireRh
          ? `Motif : ${d.commentaireRh}`
          : '',
    voir: d.fichierDepose,
    decider: props.estRh && !termine.value && d.statut === 'DEPOSE',
    occupe: occupe.value === d.id,
    nomVoir: `Voir le PDF « ${d.libelle} »`,
    ouvrir: () => ouvrirPdf(d),
    valider: () =>
      action(d.id, async () => publier(avecDocument(props.dossier, await validerDocument(d.id)), `Document « ${d.libelle} » validé.`), 'La validation a échoué.'),
    refuser: () => {
      motifRefus.value = ''
      refusEnCours.value = d
    },
  })),
)
const nouveauDocument = ref('')
const ajoutImpossible = computed(() => nouveauDocument.value.trim().length === 0)
const ajouterDocument = () =>
  action(
    'ajout-doc',
    async () => {
      const libelle = nouveauDocument.value.trim()
      publier(await demanderDocument(props.dossier.id, libelle), `Document « ${libelle} » demandé à l’employé.`)
      nouveauDocument.value = ''
    },
    'Le document n’a pas pu être ajouté.',
  )

// --- Clôture (RH) ---
const blocages = computed(() => blocagesCloture(props.dossier))
const clotureImpossible = computed(() => blocages.value.length > 0)
const texteBlocages = computed(() => `Pour clôturer : ${blocages.value.join(' et ')}.`)
const cloturer = () =>
  action('cloture', async () => publier(await terminerDossier(props.dossier.id), 'Dossier clôturé.'), 'Le dossier n’a pas pu être clôturé.')

// --- En-tête ---
const resume = computed(() => {
  const d = props.dossier
  const faites = d.etapes.filter((e) => e.terminee).length
  return {
    etapes: `${faites} étape${faites > 1 ? 's' : ''} sur ${d.etapes.length}`,
    documents: `${d.documentsValides} document${d.documentsValides > 1 ? 's' : ''} validé${d.documentsValides > 1 ? 's' : ''} sur ${d.documentsTotal}`,
    statut: d.statut === 'TERMINE' ? 'Terminé' : 'En cours',
    largeur: `${d.progression}%`,
    mentor: d.mentorNom ?? 'Aucun mentor',
  }
})
</script>

<template>
  <article class="dossier">
    <header class="entete-dossier">
      <div>
        <p class="poste">{{ dossier.poste }}</p>
        <h1>{{ dossier.employeNom }}</h1>
        <p class="discret">{{ dossier.employeEmail }}</p>
      </div>
      <span class="statut" :class="{ 'statut-termine': termine }">{{ resume.statut }}</span>
    </header>

    <div class="avancement">
      <div
        class="jauge-onb"
        role="progressbar"
        :aria-valuenow="dossier.progression"
        aria-valuemin="0"
        aria-valuemax="100"
        :aria-valuetext="`${dossier.progression} %, ${resume.etapes}`"
      >
        <span :style="{ width: resume.largeur }" />
      </div>
      <p>
        <strong>{{ dossier.progression }} %</strong> · {{ resume.etapes }} · {{ resume.documents }}
      </p>
    </div>

    <p class="visuellement-cache" role="status">{{ annonce }}</p>
    <Message v-if="erreur" severity="error" :closable="true" @close="erreur = null">{{ erreur }}</Message>

    <section class="bloc-onb" aria-labelledby="titre-orga">
      <h2 id="titre-orga">Organisation</h2>
      <div v-if="estRh && !termine" class="orga">
        <form class="champ-ligne" @submit.prevent="enregistrerMentor">
          <label for="mentor">Mentor</label>
          <div class="saisie-ligne">
            <select id="mentor" v-model="mentorChoisi" class="champ-onb">
              <option value="" disabled>Choisir un recruteur ou un RH</option>
              <option v-for="m in optionsMentor" :key="m.id" :value="m.id">{{ m.libelle }}</option>
            </select>
            <Button type="submit" label="Enregistrer" severity="secondary" :disabled="!mentorModifie" :loading="occupe === 'mentor'" />
          </div>
        </form>
        <form class="champ-ligne" @submit.prevent="enregistrerDate">
          <label for="arrivee">Date d’arrivée</label>
          <div class="saisie-ligne">
            <input id="arrivee" v-model="dateChoisie" type="date" class="champ-onb" />
            <Button type="submit" label="Enregistrer" severity="secondary" :disabled="!dateModifiee" :loading="occupe === 'date'" />
          </div>
        </form>
      </div>
      <dl v-else class="orga-lecture">
        <div>
          <dt>Mentor</dt>
          <dd>{{ resume.mentor }}</dd>
        </div>
        <div>
          <dt>Date d’arrivée</dt>
          <dd>{{ dateArriveeTexte }}</dd>
        </div>
      </dl>
    </section>

    <section class="bloc-onb" aria-labelledby="titre-etapes">
      <h2 id="titre-etapes">Parcours d’intégration</h2>
      <p v-if="etapes.length === 0" class="discret">Aucune étape dans ce dossier.</p>
      <ol class="etapes">
        <li v-for="e in etapes" :key="e.id" :class="{ fait: e.terminee }">
          <input
            :id="e.idCase"
            type="checkbox"
            :checked="e.terminee"
            :disabled="!peutCocher || e.occupee"
            @change="e.basculer"
          />
          <label :for="e.idCase">
            <span class="libelle">{{ e.libelle }}</span>
            <span v-if="e.description" class="discret">{{ e.description }}</span>
          </label>
        </li>
      </ol>
    </section>

    <section class="bloc-onb" aria-labelledby="titre-docs">
      <h2 id="titre-docs">Documents administratifs</h2>
      <p v-if="documents.length === 0" class="discret">Aucun document demandé.</p>
      <ul class="documents">
        <li v-for="d in documents" :key="d.id">
          <div class="doc-texte">
            <span class="libelle">{{ d.libelle }}</span>
            <span class="pastille" :class="d.classe">{{ d.statut }}</span>
            <span v-if="d.detail" class="discret">{{ d.detail }}</span>
          </div>
          <div class="doc-actions">
            <Button v-if="d.voir" label="Voir le PDF" icon="pi pi-external-link" text :aria-label="d.nomVoir" :disabled="d.occupe" @click="d.ouvrir" />
            <template v-if="d.decider">
              <Button label="Valider" :loading="d.occupe" @click="d.valider" />
              <Button label="Refuser" severity="secondary" outlined :disabled="d.occupe" @click="d.refuser" />
            </template>
          </div>
        </li>
      </ul>
      <form v-if="estRh && !termine" class="ajout-doc" @submit.prevent="ajouterDocument">
        <label for="nouveau-doc">Demander un autre document</label>
        <div class="saisie-ligne">
          <input id="nouveau-doc" v-model="nouveauDocument" class="champ-onb" maxlength="255" placeholder="Ex. : attestation de sécurité sociale" />
          <Button type="submit" label="Ajouter" severity="secondary" :disabled="ajoutImpossible" :loading="occupe === 'ajout-doc'" />
        </div>
      </form>
    </section>

    <section v-if="estRh && !termine" class="bloc-onb cloture" aria-labelledby="titre-cloture">
      <h2 id="titre-cloture">Clôture</h2>
      <p v-if="clotureImpossible" class="discret">{{ texteBlocages }}</p>
      <p v-else class="discret">Tout est prêt : l’intégration peut être clôturée.</p>
      <Button label="Clôturer le dossier" :disabled="clotureImpossible" :loading="occupe === 'cloture'" @click="cloturer" />
    </section>

    <Dialog v-model:visible="refusVisible" modal header="Refuser le document" :style="{ width: 'min(460px, 95vw)' }">
      <form class="refus" @submit.prevent="confirmerRefus">
        <p class="discret">« {{ refusEnCours?.libelle }} ». L’employé verra ce motif et pourra déposer une nouvelle version.</p>
        <label for="motif">Motif du refus</label>
        <textarea id="motif" v-model="motifRefus" class="champ-onb" rows="3" placeholder="Ex. : document illisible, merci d’envoyer un scan en couleur." />
        <div class="pied-refus">
          <Button type="button" label="Annuler" text severity="secondary" @click="refusVisible = false" />
          <Button type="submit" label="Refuser le document" severity="danger" :disabled="motifVide" :loading="occupe === refusEnCours?.id" />
        </div>
      </form>
    </Dialog>
  </article>
</template>

<style scoped>
.dossier {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.entete-dossier {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}
.entete-dossier h1 {
  margin: 2px 0;
}
.poste {
  margin: 0;
  font-weight: 600;
  color: #0b5c63;
}
.discret {
  margin: 0;
  font-size: 14px;
  color: #4a6166;
}
.statut {
  flex-shrink: 0;
  padding: 4px 10px;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 700;
  background: #fdf0d5;
  color: #7a4a05;
}
.statut-termine {
  background: #ddf0e3;
  color: #1e6b42;
}
.avancement p {
  margin: 6px 0 0;
  font-size: 14px;
  color: #4a6166;
}
.jauge-onb {
  height: 10px;
  border-radius: 5px;
  background: #e1e9e8;
  overflow: hidden;
}
.jauge-onb span {
  display: block;
  height: 100%;
  border-radius: 5px;
  background: #0b5c63;
  transition: width 0.3s ease-out;
}
.bloc-onb {
  background: #fff;
  border: 1px solid var(--p-trait-leger);
  border-radius: var(--p-rayon-surface);
  box-shadow: var(--p-ombre);
  padding: 16px 18px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.bloc-onb h2 {
  margin: 0;
  font-size: 1.05rem;
}
.orga {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
  gap: 16px;
}
.champ-ligne,
.ajout-doc,
.refus {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.champ-ligne label,
.ajout-doc label,
.refus label {
  font-weight: 600;
  font-size: 14px;
}
.saisie-ligne {
  display: flex;
  gap: 8px;
}
.champ-onb {
  flex: 1;
  min-width: 0;
  min-height: 42px;
  font: inherit;
  font-size: 16px;
  padding: 8px 10px;
  border: 1px solid #7f9a9b;
  border-radius: 8px;
  background: #fff;
}
textarea.champ-onb {
  resize: vertical;
  line-height: 1.5;
}
.orga-lecture {
  margin: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 12px 40px;
}
.orga-lecture dt {
  font-size: 13px;
  color: #4a6166;
}
.orga-lecture dd {
  margin: 2px 0 0;
  font-weight: 600;
}
.etapes,
.documents {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
}
.etapes li {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  padding: 10px 0;
  border-top: 1px solid #eef2f1;
}
.etapes li:first-child,
.documents li:first-child {
  border-top: 0;
}
.etapes input {
  width: 22px;
  height: 22px;
  margin: 1px 0 0;
  accent-color: #0b5c63;
  flex-shrink: 0;
  cursor: pointer;
}
.etapes label {
  display: flex;
  flex-direction: column;
  gap: 2px;
  cursor: pointer;
}
.libelle {
  font-weight: 600;
}
.fait .libelle {
  color: #4a6166;
  text-decoration: line-through;
  text-decoration-color: #9cb3b1;
}
.documents li {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 8px 16px;
  padding: 12px 0;
  border-top: 1px solid #eef2f1;
}
.doc-texte {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
  min-width: 0;
}
.doc-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.pastille {
  font-size: 12px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 6px;
}
.doc-attendu {
  background: #eef2f1;
  color: #3d5459;
}
.doc-depose {
  background: #fdf0d5;
  color: #7a4a05;
}
.doc-valide {
  background: #ddf0e3;
  color: #1e6b42;
}
.doc-refuse {
  background: #fbe4df;
  color: #8e2e1b;
}
.cloture {
  align-items: flex-start;
}
.pied-refus {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 6px;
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
  .jauge-onb span {
    transition: none;
  }
}
</style>
