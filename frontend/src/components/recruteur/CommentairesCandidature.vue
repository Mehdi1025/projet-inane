<script setup lang="ts">
import { ajouterCommentaire, listerCommentaires } from '@/api/commentaire'
import type { Candidature, CommentaireCandidature } from '@/types'
import { LIBELLES_STATUT_CANDIDATURE } from '@/utils/candidatures'
import { messageErreur } from '@/utils/erreurs'
import Button from 'primevue/button'
import { computed, ref, useId } from 'vue'

// F7 — notes internes sur une candidature (CommentaireController).
// Repliées par défaut, chargées à la première ouverture. Le candidat ne les voit jamais.
// compact : libellé court « Notes », pour les cartes étroites du pipeline.
const props = defineProps<{ candidature: Candidature; compact?: boolean }>()

const MAX = 5000
const id = useId()
const ouvert = ref(false)
const charge = ref(false)
const etat = ref<'repos' | 'chargement' | 'erreur'>('repos')
const notes = ref<CommentaireCandidature[]>([])
const brouillon = ref('')
const envoi = ref(false)
const erreurEnvoi = ref<string | null>(null)
const annonce = ref('')

async function charger() {
  etat.value = 'chargement'
  try {
    notes.value = await listerCommentaires(props.candidature.id)
    charge.value = true
    etat.value = 'repos'
  } catch {
    etat.value = 'erreur'
  }
}

function basculer() {
  ouvert.value = !ouvert.value
  if (ouvert.value && !charge.value) void charger()
}

async function envoyer() {
  const contenu = brouillon.value.trim()
  if (!contenu || envoi.value) return
  envoi.value = true
  erreurEnvoi.value = null
  try {
    notes.value.push(await ajouterCommentaire(props.candidature.id, contenu))
    brouillon.value = ''
    annonce.value = 'Note ajoutée.'
  } catch (e) {
    erreurEnvoi.value = messageErreur(e, 'La note n’a pas pu être ajoutée. Votre texte est conservé.')
  } finally {
    envoi.value = false
  }
}

const formatDate = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })
const libelleBase = computed(() => (props.compact ? 'Notes' : 'Notes internes'))
const libelleBouton = computed(() => (charge.value ? `${libelleBase.value} (${notes.value.length})` : libelleBase.value))
const icone = computed(() => (ouvert.value ? 'pi pi-chevron-up' : 'pi pi-chevron-down'))
const lignes = computed(() =>
  notes.value.map((n) => ({
    id: n.id,
    auteur: n.auteurNom,
    date: formatDate.format(new Date(n.createdAt)),
    dateIso: n.createdAt,
    etape: LIBELLES_STATUT_CANDIDATURE[n.statutCandidature],
    contenu: n.contenu,
  })),
)
const reste = computed(() => MAX - brouillon.value.length)
const compteur = computed(() => (reste.value < 500 ? `${reste.value} caractères restants` : ''))
const envoiImpossible = computed(() => brouillon.value.trim().length === 0)
const chargement = computed(() => etat.value === 'chargement')
const erreur = computed(() => etat.value === 'erreur')
const vide = computed(() => etat.value === 'repos' && charge.value && notes.value.length === 0)
const idPanneau = `${id}-notes`
const idSaisie = `${id}-saisie`
</script>

<template>
  <div class="notes">
    <button type="button" class="declencheur" :aria-expanded="ouvert" :aria-controls="idPanneau" @click="basculer">
      <i :class="icone" aria-hidden="true" />
      {{ libelleBouton }}
    </button>

    <div v-show="ouvert" :id="idPanneau" class="panneau">
      <p class="discret">Visibles seulement par les recruteurs et les RH.</p>
      <p v-if="chargement" class="discret" role="status">Chargement des notes…</p>
      <p v-else-if="erreur" class="alerte" role="alert">
        Les notes n’ont pas pu être chargées.
        <button type="button" class="lien-texte" @click="charger">Réessayer</button>
      </p>
      <p v-else-if="vide" class="discret">Aucune note pour l’instant.</p>
      <ol v-if="lignes.length" class="fil">
        <li v-for="n in lignes" :key="n.id">
          <p class="entete">
            <strong>{{ n.auteur }}</strong>
            <time :datetime="n.dateIso">{{ n.date }}</time>
            <span class="etape">Étape : {{ n.etape }}</span>
          </p>
          <p class="texte-note">{{ n.contenu }}</p>
        </li>
      </ol>

      <form class="saisie" @submit.prevent="envoyer">
        <label :for="idSaisie">Ajouter une note</label>
        <textarea
          :id="idSaisie"
          v-model="brouillon"
          rows="2"
          :maxlength="MAX"
          placeholder="Ex. : bon échange téléphonique, disponible en mars."
          @keydown.ctrl.enter.prevent="envoyer"
          @keydown.meta.enter.prevent="envoyer"
        />
        <p v-if="erreurEnvoi" class="alerte" role="alert">{{ erreurEnvoi }}</p>
        <div class="pied">
          <span class="discret">{{ compteur }}</span>
          <Button type="submit" size="small" label="Ajouter la note" :loading="envoi" :disabled="envoiImpossible" />
        </div>
      </form>
      <p class="visuellement-cache" role="status">{{ annonce }}</p>
    </div>
  </div>
</template>

<style scoped>
.notes {
  flex-basis: 100%;
}
.declencheur {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 40px;
  padding: 0 4px;
  border: 0;
  background: none;
  font: inherit;
  font-weight: 600;
  font-size: 14px;
  color: #0b5c63;
  text-align: left;
  white-space: nowrap;
  cursor: pointer;
}
.declencheur:focus-visible,
.lien-texte:focus-visible {
  outline: 3px solid #0b5c63;
  outline-offset: 2px;
  border-radius: 4px;
}
.panneau {
  margin-top: 4px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #f4f8f7;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.discret {
  margin: 0;
  font-size: 13px;
  color: #4a6166;
}
.alerte {
  margin: 0;
  font-size: 14px;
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
.fil {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.fil li {
  display: block;
  padding: 10px 12px;
  border: 0;
  border-left: 3px solid #9cc8c4;
  border-radius: 0 8px 8px 0;
  background: #fff;
}
.entete {
  margin: 0 0 4px;
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
  font-size: 13px;
  color: #4a6166;
}
.entete strong {
  color: #16302f;
}
.texte-note {
  margin: 0;
  white-space: pre-line;
  line-height: 1.5;
  overflow-wrap: anywhere;
}
.saisie {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.saisie label {
  font-weight: 600;
  font-size: 14px;
}
.saisie textarea {
  font: inherit;
  font-size: 16px;
  padding: 8px 10px;
  border: 1px solid #7f9a9b;
  border-radius: 8px;
  resize: vertical;
  line-height: 1.5;
}
.pied {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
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
