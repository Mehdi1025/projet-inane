<script setup lang="ts">
import { ajouterModeleEtape, listerModeleEtapes, modifierModeleEtape, supprimerModeleEtape } from '@/api/onboarding'
import type { ModeleEtapeOnboarding } from '@/types'
import { messageErreur } from '@/utils/erreurs'
import Button from 'primevue/button'
import Message from 'primevue/message'
import { computed, onMounted, reactive, ref } from 'vue'

// F8 — modèle d'étapes (RH) : il est copié dans chaque nouveau dossier.
// Le modifier ne change pas les dossiers déjà créés.
const etapes = ref<ModeleEtapeOnboarding[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')
const erreur = ref<string | null>(null)
const annonce = ref('')
const occupe = ref<string | null>(null)

async function charger() {
  etat.value = 'chargement'
  try {
    etapes.value = await listerModeleEtapes()
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
}
onMounted(charger)

const triees = computed(() => [...etapes.value].sort((a, b) => a.ordre - b.ordre))
const prochainOrdre = computed(() => (etapes.value.length ? Math.max(...etapes.value.map((e) => e.ordre)) + 1 : 1))

// Édition : une ligne à la fois (null = aucune, 'nouvelle' = ajout).
const enEdition = ref<string | null>(null)
const form = reactive({ libelle: '', description: '', ordre: 1 })
const formInvalide = computed(() => form.libelle.trim().length === 0)

function editer(e: ModeleEtapeOnboarding | null) {
  enEdition.value = e ? e.id : 'nouvelle'
  form.libelle = e?.libelle ?? ''
  form.description = e?.description ?? ''
  form.ordre = e?.ordre ?? prochainOrdre.value
  erreur.value = null
}
function annuler() {
  enEdition.value = null
}

async function enregistrer() {
  if (formInvalide.value || !enEdition.value) return
  const id = enEdition.value
  const payload = { ordre: Number(form.ordre), libelle: form.libelle.trim(), description: form.description.trim() || null }
  occupe.value = id
  erreur.value = null
  try {
    if (id === 'nouvelle') {
      etapes.value.push(await ajouterModeleEtape(payload))
      annonce.value = `Étape « ${payload.libelle} » ajoutée au modèle.`
    } else {
      const maj = await modifierModeleEtape(id, payload)
      etapes.value = etapes.value.map((e) => (e.id === id ? maj : e))
      annonce.value = `Étape « ${payload.libelle} » modifiée.`
    }
    enEdition.value = null
  } catch (e) {
    erreur.value = messageErreur(e, 'L’étape n’a pas pu être enregistrée.')
  } finally {
    occupe.value = null
  }
}

const aSupprimer = ref<string | null>(null)
async function supprimer(e: ModeleEtapeOnboarding) {
  if (aSupprimer.value !== e.id) {
    aSupprimer.value = e.id // premier clic : demande de confirmation sur la ligne
    return
  }
  occupe.value = e.id
  erreur.value = null
  try {
    await supprimerModeleEtape(e.id)
    etapes.value = etapes.value.filter((x) => x.id !== e.id)
    annonce.value = `Étape « ${e.libelle} » retirée du modèle.`
  } catch (err) {
    erreur.value = messageErreur(err, 'L’étape n’a pas pu être supprimée.')
  } finally {
    occupe.value = null
    aSupprimer.value = null
  }
}

const lignes = computed(() =>
  triees.value.map((e) => ({
    ...e,
    edition: enEdition.value === e.id,
    occupee: occupe.value === e.id,
    confirmer: aSupprimer.value === e.id,
    libelleSupprimer: aSupprimer.value === e.id ? 'Confirmer la suppression' : 'Supprimer',
    editer: () => editer(e),
    supprimer: () => supprimer(e),
    annulerSuppression: () => (aSupprimer.value = null),
  })),
)
const ajoutOuvert = computed(() => enEdition.value === 'nouvelle')
</script>

<template>
  <section class="modele" aria-labelledby="titre-modele">
    <div class="entete-modele">
      <div>
        <h2 id="titre-modele">Modèle de parcours</h2>
        <p class="discret">Ces étapes sont copiées dans chaque nouveau dossier. Les dossiers existants ne changent pas.</p>
      </div>
      <Button v-if="!ajoutOuvert" label="Ajouter une étape" icon="pi pi-plus" severity="secondary" @click="editer(null)" />
    </div>

    <p class="visuellement-cache" role="status">{{ annonce }}</p>
    <Message v-if="erreur" severity="error" :closable="true" @close="erreur = null">{{ erreur }}</Message>
    <p v-if="etat === 'chargement'" class="discret">Chargement du modèle…</p>
    <p v-else-if="etat === 'erreur'" class="discret">
      Le modèle n’a pas pu être chargé.
      <button type="button" class="lien-texte" @click="charger">Réessayer</button>
    </p>

    <ol v-else class="liste-modele">
      <li v-for="l in lignes" :key="l.id">
        <form v-if="l.edition" class="edition" @submit.prevent="enregistrer">
          <div class="champs">
            <label class="petit">Ordre<input v-model.number="form.ordre" type="number" min="0" class="champ-m" /></label>
            <label class="large">Étape<input v-model="form.libelle" class="champ-m" maxlength="255" required /></label>
          </div>
          <label>Description (facultatif)<textarea v-model="form.description" rows="2" class="champ-m" /></label>
          <div class="pied">
            <Button type="button" label="Annuler" text severity="secondary" @click="annuler" />
            <Button type="submit" label="Enregistrer" :disabled="formInvalide" :loading="l.occupee" />
          </div>
        </form>
        <template v-else>
          <span class="ordre">{{ l.ordre }}</span>
          <div class="texte-m">
            <span class="libelle">{{ l.libelle }}</span>
            <span v-if="l.description" class="discret">{{ l.description }}</span>
          </div>
          <div class="actions-m">
            <Button label="Modifier" text :disabled="enEdition !== null" @click="l.editer" />
            <Button :label="l.libelleSupprimer" text severity="danger" :loading="l.occupee" @click="l.supprimer" />
            <Button v-if="l.confirmer" label="Annuler" text severity="secondary" @click="l.annulerSuppression" />
          </div>
        </template>
      </li>
      <li v-if="ajoutOuvert">
        <form class="edition" @submit.prevent="enregistrer">
          <div class="champs">
            <label class="petit">Ordre<input v-model.number="form.ordre" type="number" min="0" class="champ-m" /></label>
            <label class="large">Étape<input v-model="form.libelle" class="champ-m" maxlength="255" required placeholder="Ex. : déjeuner avec l’équipe" /></label>
          </div>
          <label>Description (facultatif)<textarea v-model="form.description" rows="2" class="champ-m" /></label>
          <div class="pied">
            <Button type="button" label="Annuler" text severity="secondary" @click="annuler" />
            <Button type="submit" label="Ajouter au modèle" :disabled="formInvalide" :loading="occupe === 'nouvelle'" />
          </div>
        </form>
      </li>
    </ol>
  </section>
</template>

<style scoped>
.modele {
  background: #fff;
  border: 1px solid var(--p-trait-leger);
  border-radius: var(--p-rayon-surface);
  box-shadow: var(--p-ombre);
  padding: 16px 18px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.entete-modele {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}
h2 {
  margin: 0;
  font-size: 1.05rem;
}
.discret {
  margin: 0;
  font-size: 14px;
  color: #4a6166;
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
.liste-modele {
  list-style: none;
  margin: 0;
  padding: 0;
}
.liste-modele li {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 14px;
  padding: 10px 0;
  border-top: 1px solid #eef2f1;
}
.liste-modele li:first-child {
  border-top: 0;
}
.ordre {
  width: 28px;
  height: 28px;
  border-radius: 14px;
  background: #e1eeec;
  color: #0b5c63;
  font-weight: 700;
  font-size: 13px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  font-variant-numeric: tabular-nums;
}
.texte-m {
  flex: 1 1 240px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.libelle {
  font-weight: 600;
}
.actions-m {
  display: flex;
  gap: 4px;
}
.edition {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 12px;
  background: #f4f8f7;
  border-radius: 10px;
}
.edition label {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-weight: 600;
  font-size: 14px;
}
.champs {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.petit {
  width: 90px;
}
.large {
  flex: 1 1 220px;
}
.champ-m {
  font: inherit;
  font-weight: 400;
  font-size: 16px;
  padding: 8px 10px;
  border: 1px solid #7f9a9b;
  border-radius: 8px;
  background: #fff;
}
textarea.champ-m {
  resize: vertical;
}
.pied {
  display: flex;
  justify-content: flex-end;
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
