<script setup lang="ts">
import { creerOffre, modifierOffre, type OffrePayload } from '@/api/offre'
import type { Offre, TypeContrat } from '@/types'
import { messageErreur } from '@/utils/erreurs'
import { LIBELLES_CONTRAT } from '@/utils/offres'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import Message from 'primevue/message'
import { computed, nextTick, reactive, ref, watch } from 'vue'

// Création (offre = null) ou modification d'une offre. Une offre créée reste en brouillon.
const props = defineProps<{ visible: boolean; offre: Offre | null }>()
const emit = defineEmits<{ 'update:visible': [boolean]; enregistre: [offre: Offre] }>()

const CONTRATS = (Object.keys(LIBELLES_CONTRAT) as TypeContrat[]).map((v) => ({ valeur: v, libelle: LIBELLES_CONTRAT[v] }))

const form = reactive({
  titre: '',
  lieu: '',
  typeContrat: 'CDI' as TypeContrat,
  salaireMin: '' as string | number,
  salaireMax: '' as string | number,
  description: '',
  competences: [] as string[],
})
const nouvelleCompetence = ref('')
const tente = ref(false)
const chargement = ref(false)
const erreur = ref<string | null>(null)

watch(
  () => props.visible,
  (ouvert) => {
    if (!ouvert) return
    const o = props.offre
    form.titre = o?.titre ?? ''
    form.lieu = o?.lieu ?? ''
    form.typeContrat = o?.typeContrat ?? 'CDI'
    form.salaireMin = o?.salaireMin ?? ''
    form.salaireMax = o?.salaireMax ?? ''
    form.description = o?.description ?? ''
    form.competences = [...(o?.competences ?? [])]
    nouvelleCompetence.value = ''
    tente.value = false
    erreur.value = null
  },
)

function ajouterCompetence() {
  // On accepte plusieurs compétences séparées par des virgules.
  const ajouts = nouvelleCompetence.value
    .split(',')
    .map((c) => c.trim())
    .filter((c) => c.length > 0 && !form.competences.some((x) => x.toLowerCase() === c.toLowerCase()))
  form.competences.push(...ajouts)
  nouvelleCompetence.value = ''
}

function retirerCompetence(c: string) {
  form.competences = form.competences.filter((x) => x !== c)
}

const versNombre = (v: string | number) => (v === '' || v === null ? null : Number(v))
const min = computed(() => versNombre(form.salaireMin))
const max = computed(() => versNombre(form.salaireMax))

const erreurs = computed(() => ({
  titre: form.titre.trim() ? '' : 'Indiquez l’intitulé du poste.',
  lieu: form.lieu.trim() ? '' : 'Indiquez le lieu.',
  description: form.description.trim() ? '' : 'Décrivez le poste et les missions.',
  salaire: min.value !== null && max.value !== null && min.value > max.value ? 'Le minimum doit être inférieur au maximum.' : '',
}))
const visibles = computed(() => (tente.value ? erreurs.value : { titre: '', lieu: '', description: '', salaire: '' }))
const valide = computed(() => Object.values(erreurs.value).every((e) => e === ''))
const titreDialogue = computed(() => (props.offre ? 'Modifier l’offre' : 'Créer une offre'))
const libelleBouton = computed(() => (props.offre ? 'Enregistrer' : 'Créer le brouillon'))
const puces = computed(() => form.competences.map((c) => ({ nom: c, retirer: () => retirerCompetence(c), libelle: `Retirer ${c}` })))

async function soumettre() {
  tente.value = true
  if (nouvelleCompetence.value.trim()) ajouterCompetence()
  if (!valide.value) {
    // Amène le premier champ en erreur à l'écran et y place le focus.
    await nextTick()
    document.querySelector<HTMLElement>('.formulaire [aria-invalid="true"]')?.focus()
    return
  }
  const payload: OffrePayload = {
    titre: form.titre.trim(),
    description: form.description.trim(),
    lieu: form.lieu.trim(),
    typeContrat: form.typeContrat,
    salaireMin: min.value,
    salaireMax: max.value,
    competences: form.competences,
  }
  chargement.value = true
  erreur.value = null
  try {
    const offre = props.offre ? await modifierOffre(props.offre.id, payload) : await creerOffre(payload)
    emit('enregistre', offre)
    emit('update:visible', false)
  } catch (e) {
    erreur.value = messageErreur(e, 'L’offre n’a pas pu être enregistrée.')
  } finally {
    chargement.value = false
  }
}
</script>

<template>
  <Dialog
    :visible="visible"
    modal
    :header="titreDialogue"
    :style="{ width: 'min(640px, 95vw)' }"
    @update:visible="emit('update:visible', $event)"
  >
    <form class="formulaire" novalidate @submit.prevent="soumettre">
      <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>

      <div class="groupe">
        <label for="o-titre">Intitulé du poste</label>
        <input id="o-titre" v-model="form.titre" class="champ" maxlength="255" :aria-invalid="Boolean(visibles.titre)" aria-describedby="err-titre" />
        <span id="err-titre" class="erreur-champ">{{ visibles.titre }}</span>
      </div>

      <div class="ligne">
        <div class="groupe">
        <label for="o-lieu">Lieu</label>
        <input id="o-lieu" v-model="form.lieu" class="champ" maxlength="255" :aria-invalid="Boolean(visibles.lieu)" aria-describedby="err-lieu" />
        <span id="err-lieu" class="erreur-champ">{{ visibles.lieu }}</span>
      </div>
        <label>
          Type de contrat
          <select v-model="form.typeContrat" class="champ">
            <option v-for="c in CONTRATS" :key="c.valeur" :value="c.valeur">{{ c.libelle }}</option>
          </select>
        </label>
      </div>

      <fieldset class="ligne">
        <legend>Salaire annuel brut, en euros (facultatif)</legend>
        <label>
          Minimum
          <input v-model="form.salaireMin" class="champ" :aria-invalid="Boolean(visibles.salaire)" type="number" min="0" step="500" inputmode="numeric" aria-describedby="err-salaire" />
        </label>
        <label>
          Maximum
          <input v-model="form.salaireMax" class="champ" type="number" min="0" step="500" inputmode="numeric" aria-describedby="err-salaire" />
        </label>
        <span id="err-salaire" class="erreur-champ pleine">{{ visibles.salaire }}</span>
      </fieldset>

      <div class="bloc">
        <label for="nouvelle-competence">Compétences attendues</label>
        <p class="aide">Elles servent au score de correspondance des CV. Appuyez sur Entrée pour ajouter.</p>
        <div class="saisie-puce">
          <input
            id="nouvelle-competence"
            v-model="nouvelleCompetence"
            class="champ"
            placeholder="Vue.js, Spring Boot…"
            @keydown.enter.prevent="ajouterCompetence"
          />
          <Button type="button" label="Ajouter" severity="secondary" @click="ajouterCompetence" />
        </div>
        <ul v-if="puces.length" class="puces">
          <li v-for="p in puces" :key="p.nom">
            {{ p.nom }}
            <button type="button" :aria-label="p.libelle" @click="p.retirer"><i class="pi pi-times" aria-hidden="true" /></button>
          </li>
        </ul>
      </div>

      <div class="groupe">
        <label for="o-description">Description du poste</label>
        <textarea
          id="o-description"
          v-model="form.description"
          class="champ"
          rows="7"
          :aria-invalid="Boolean(visibles.description)"
          aria-describedby="err-description"
        />
        <span id="err-description" class="erreur-champ">{{ visibles.description }}</span>
      </div>

      <div class="actions">
        <Button type="button" label="Annuler" severity="secondary" text @click="emit('update:visible', false)" />
        <Button type="submit" :label="libelleBouton" :loading="chargement" />
      </div>
    </form>
  </Dialog>
</template>

<style scoped>
.formulaire {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.groupe,
label,
.bloc {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-weight: 600;
  font-size: 14px;
}
.ligne > label,
.ligne > .groupe {
  flex: 1 1 200px;
}
.groupe > label {
  display: block;
}
.ligne {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  border: 0;
  padding: 0;
  margin: 0;
}
legend {
  font-weight: 600;
  font-size: 14px;
  margin-bottom: 6px;
  padding: 0;
}
.champ {
  font: inherit;
  font-weight: 400;
  font-size: 16px;
  padding: 9px 11px;
  border-radius: 8px;
  border: 1px solid #7f9a9b;
  width: 100%;
  box-sizing: border-box;
}
.champ[aria-invalid='true'] {
  border-color: #b42318;
}
textarea.champ {
  resize: vertical;
  line-height: 1.5;
}
.erreur-champ {
  color: #b42318;
  font-weight: 400;
  font-size: 13px;
}
.erreur-champ:empty {
  display: none;
}
.pleine {
  flex-basis: 100%;
}
.aide {
  margin: 0;
  font-weight: 400;
  font-size: 13px;
  color: #4a6166;
}
.saisie-puce {
  display: flex;
  gap: 8px;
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
  gap: 2px;
  padding-left: 10px;
  border-radius: 6px;
  background: #dcedec;
  color: #0a4a50;
  font-weight: 600;
  font-size: 13px;
}
.puces button {
  border: 0;
  background: none;
  width: 32px;
  height: 32px;
  color: inherit;
  cursor: pointer;
}
.actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
