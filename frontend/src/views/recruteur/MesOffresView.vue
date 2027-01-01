<script setup lang="ts">
import { cloturerOffre, listerMesOffres, publierOffre, supprimerOffre } from '@/api/offre'
import DialogueOffre from '@/components/recruteur/DialogueOffre.vue'
import { useAuthStore } from '@/stores/auth'
import type { Offre, StatutOffre } from '@/types'
import { messageErreur } from '@/utils/erreurs'
import { fourchetteSalaire, LIBELLES_CONTRAT, LIBELLES_STATUT_OFFRE } from '@/utils/offres'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import Message from 'primevue/message'
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'

// F5 — back-office des offres : créer, modifier, publier, clôturer, supprimer (API OffreController).
// Règles du back : seul un brouillon se publie ou se supprime, seule une offre publiée se clôture,
// une offre clôturée ou archivée ne se modifie plus.

const auth = useAuthStore()
const offres = ref<Offre[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')
const filtre = ref<'TOUTES' | StatutOffre>('TOUTES')
const annonce = ref('')
const erreurAction = ref<string | null>(null)
const enCours = ref<string | null>(null)

async function charger() {
  etat.value = 'chargement'
  try {
    offres.value = await listerMesOffres()
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
}
onMounted(charger)

function remplacer(offre: Offre) {
  const i = offres.value.findIndex((o) => o.id === offre.id)
  if (i >= 0) offres.value.splice(i, 1, offre)
  else offres.value.unshift(offre)
}

// --- Création / modification ---
const dialogueVisible = ref(false)
const offreEditee = ref<Offre | null>(null)
function ouvrirCreation() {
  offreEditee.value = null
  dialogueVisible.value = true
}
function ouvrirModification(o: Offre) {
  offreEditee.value = o
  dialogueVisible.value = true
}
function apresEnregistrement(o: Offre) {
  const nouvelle = !offres.value.some((x) => x.id === o.id)
  remplacer(o)
  annonce.value = nouvelle ? `Brouillon « ${o.titre} » créé.` : `Offre « ${o.titre} » enregistrée.`
}

// --- Actions qui demandent confirmation ---
type TypeAction = 'publier' | 'cloturer' | 'supprimer'
const ACTIONS: Record<TypeAction, { titre: string; texte: string; bouton: string; danger: boolean; fait: string }> = {
  publier: {
    titre: 'Publier l’offre ?',
    texte: 'Elle sera visible par tous les candidats et ne pourra plus être supprimée.',
    bouton: 'Publier',
    danger: false,
    fait: 'publiée',
  },
  cloturer: {
    titre: 'Clôturer l’offre ?',
    texte: 'Elle ne sera plus visible et n’acceptera plus de candidatures. Les candidatures reçues restent consultables. L’offre ne pourra plus être modifiée.',
    bouton: 'Clôturer',
    danger: true,
    fait: 'clôturée',
  },
  supprimer: {
    titre: 'Supprimer le brouillon ?',
    texte: 'Le brouillon sera supprimé définitivement.',
    bouton: 'Supprimer',
    danger: true,
    fait: 'supprimée',
  },
}
const aConfirmer = ref<{ type: TypeAction; offre: Offre } | null>(null)
const confirmationVisible = computed({
  get: () => aConfirmer.value !== null,
  set: (v: boolean) => {
    if (!v) aConfirmer.value = null
  },
})
const confirmation = computed(() => (aConfirmer.value ? { ...ACTIONS[aConfirmer.value.type], nom: aConfirmer.value.offre.titre } : null))

async function confirmer() {
  if (!aConfirmer.value) return
  const { type, offre } = aConfirmer.value
  aConfirmer.value = null
  enCours.value = offre.id
  erreurAction.value = null
  try {
    if (type === 'supprimer') {
      await supprimerOffre(offre.id)
      offres.value = offres.value.filter((o) => o.id !== offre.id)
    } else {
      remplacer(type === 'publier' ? await publierOffre(offre.id) : await cloturerOffre(offre.id))
    }
    annonce.value = `Offre « ${offre.titre} » ${ACTIONS[type].fait}.`
  } catch (e) {
    erreurAction.value = messageErreur(e, 'L’action n’a pas pu aboutir.')
  } finally {
    enCours.value = null
  }
}

// --- Affichage : tout est préparé ici ---
const routeCandidatures = computed(() => (auth.utilisateur?.role === 'RH' ? null : 'candidatures-recruteur'))
const dateLongue = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' })
const compte = (st: StatutOffre) => offres.value.filter((o) => o.statut === st).length
const onglets = computed(() =>
  (['TOUTES', 'BROUILLON', 'PUBLIEE', 'CLOTUREE'] as const).map((v) => ({
    valeur: v,
    libelle: v === 'TOUTES' ? `Toutes (${offres.value.length})` : `${LIBELLES_STATUT_OFFRE[v]}s (${compte(v)})`,
    actif: filtre.value === v,
    choisir: () => (filtre.value = v),
  })),
)
const lignes = computed(() =>
  offres.value
    .filter((o) => filtre.value === 'TOUTES' || o.statut === filtre.value)
    .map((o) => ({
      id: o.id,
      titre: o.titre,
      infos: [o.lieu, LIBELLES_CONTRAT[o.typeContrat], fourchetteSalaire(o)].filter(Boolean).join(', '),
      statut: LIBELLES_STATUT_OFFRE[o.statut],
      classeStatut: `statut-${o.statut.toLowerCase()}`,
      date: o.publieeLe ? `Publiée le ${dateLongue.format(new Date(o.publieeLe))}` : `Créée le ${dateLongue.format(new Date(o.createdAt))}`,
      occupe: enCours.value === o.id,
      peutModifier: o.statut === 'BROUILLON' || o.statut === 'PUBLIEE',
      peutPublier: o.statut === 'BROUILLON',
      peutCloturer: o.statut === 'PUBLIEE',
      peutSupprimer: o.statut === 'BROUILLON',
      voirCandidatures: routeCandidatures.value && o.statut !== 'BROUILLON' ? { name: routeCandidatures.value, query: { offre: o.id } } : null,
      modifier: () => ouvrirModification(o),
      publier: () => (aConfirmer.value = { type: 'publier', offre: o }),
      cloturer: () => (aConfirmer.value = { type: 'cloturer', offre: o }),
      supprimer: () => (aConfirmer.value = { type: 'supprimer', offre: o }),
      nomAction: (a: string) => `${a} « ${o.titre} »`,
    })),
)
const chargement = computed(() => etat.value === 'chargement')
const erreur = computed(() => etat.value === 'erreur')
const aucune = computed(() => etat.value === 'pret' && offres.value.length === 0)
const filtreVide = computed(() => etat.value === 'pret' && offres.value.length > 0 && lignes.value.length === 0)
</script>

<template>
  <section class="page offres">
    <div class="entete">
      <div>
        <h1>Mes offres</h1>
        <p class="intro">Une offre est créée en brouillon. Publiez-la pour la rendre visible aux candidats.</p>
      </div>
      <Button label="Créer une offre" icon="pi pi-plus" @click="ouvrirCreation" />
    </div>

    <p class="visuellement-cache" role="status">{{ annonce }}</p>
    <Message v-if="erreurAction" severity="error" :closable="true" @close="erreurAction = null">{{ erreurAction }}</Message>

    <div v-if="chargement" class="squelette" role="status" aria-label="Chargement des offres"><span v-for="n in 3" :key="n" /></div>
    <p v-else-if="erreur" class="alerte" role="alert">
      Les offres n’ont pas pu être chargées.
      <button type="button" class="lien" @click="charger">Réessayer</button>
    </p>
    <div v-else-if="aucune" class="vide">
      <p>Vous n’avez pas encore d’offre.</p>
      <Button label="Créer ma première offre" @click="ouvrirCreation" />
    </div>

    <template v-else>
      <div class="onglets" role="group" aria-label="Filtrer par statut">
        <button v-for="o in onglets" :key="o.valeur" type="button" :aria-pressed="o.actif" @click="o.choisir">{{ o.libelle }}</button>
      </div>

      <p v-if="filtreVide" class="vide">Aucune offre avec ce statut.</p>

      <ul v-else class="liste">
        <li v-for="l in lignes" :key="l.id" class="offre">
          <div class="texte">
            <span class="statut" :class="l.classeStatut">{{ l.statut }}</span>
            <h2>{{ l.titre }}</h2>
            <p>{{ l.infos }}</p>
            <p class="date">{{ l.date }}</p>
          </div>
          <div class="actions">
            <RouterLink v-if="l.voirCandidatures" :to="l.voirCandidatures" class="lien-action">Candidatures</RouterLink>
            <Button v-if="l.peutModifier" label="Modifier" severity="secondary" outlined :disabled="l.occupe" @click="l.modifier" />
            <Button v-if="l.peutPublier" label="Publier" :loading="l.occupe" @click="l.publier" />
            <Button v-if="l.peutCloturer" label="Clôturer" severity="secondary" outlined :loading="l.occupe" @click="l.cloturer" />
            <Button
              v-if="l.peutSupprimer"
              icon="pi pi-trash"
              severity="danger"
              text
              :aria-label="l.nomAction('Supprimer')"
              :disabled="l.occupe"
              @click="l.supprimer"
            />
          </div>
        </li>
      </ul>
    </template>

    <DialogueOffre v-model:visible="dialogueVisible" :offre="offreEditee" @enregistre="apresEnregistrement" />

    <Dialog v-model:visible="confirmationVisible" modal :header="confirmation?.titre" :style="{ width: 'min(440px, 95vw)' }">
      <p class="confirmation"><strong>{{ confirmation?.nom }}</strong></p>
      <p class="confirmation">{{ confirmation?.texte }}</p>
      <template #footer>
        <Button label="Annuler" severity="secondary" text @click="confirmationVisible = false" />
        <Button :label="confirmation?.bouton" :severity="confirmation?.danger ? 'danger' : undefined" @click="confirmer" />
      </template>
    </Dialog>
  </section>
</template>

<style scoped>
.offres {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.entete {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: flex-end;
  gap: 12px;
}
.entete h1 {
  margin: 0;
}
.intro {
  margin: 4px 0 0;
  color: #4a6166;
}
.onglets {
  display: flex;
  flex-wrap: wrap;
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
.lien-action:focus-visible {
  outline: 3px solid #0b5c63;
  outline-offset: 2px;
}
.liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.offre {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 12px 20px;
  background: #fff;
  border: 1px solid var(--p-trait-leger);
  border-radius: var(--p-rayon-surface);
  box-shadow: var(--p-ombre);
  padding: 16px 18px;
}
.texte {
  flex: 1 1 320px;
  min-width: 0;
}
.texte h2 {
  margin: 6px 0 2px;
  font-size: 1.05rem;
}
.texte p {
  margin: 0;
  color: #4a6166;
  font-size: 0.9rem;
}
.date {
  font-size: 0.85rem !important;
  margin-top: 2px !important;
}
.statut {
  display: inline-block;
  font-size: 12px;
  font-weight: 700;
  padding: 3px 8px;
  border-radius: 6px;
}
.statut-brouillon {
  background: #eef2f1;
  color: #3d5459;
}
.statut-publiee {
  background: #ddf0e3;
  color: #1e6b42;
}
.statut-cloturee,
.statut-archivee {
  background: #f1e9e7;
  color: #6e3a2e;
}
.actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}
.lien-action {
  font-weight: 600;
  text-decoration: underline;
  padding: 0 6px;
  min-height: 40px;
  display: inline-flex;
  align-items: center;
}
.vide {
  margin: 0;
  padding: 20px;
  border-radius: 12px;
  background: #fff;
  border: 1px dashed #b9cbc9;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 12px;
  color: #4a6166;
}
.vide p {
  margin: 0;
}
.alerte {
  color: #8e2e1b;
}
.lien {
  text-decoration: underline;
}
.squelette {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.squelette span {
  height: 88px;
  border-radius: 12px;
  background: #eef2f1;
}
.confirmation {
  margin: 0 0 8px;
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
