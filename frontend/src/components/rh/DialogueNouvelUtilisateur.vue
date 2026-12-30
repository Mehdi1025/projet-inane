<script setup lang="ts">
import { creerUtilisateur } from '@/api/utilisateur'
import type { Utilisateur } from '@/types'
import { messageErreur } from '@/utils/erreurs'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import Message from 'primevue/message'
import { computed, nextTick, reactive, ref, watch } from 'vue'

// F4 — la RH crée le compte d'un collègue (recruteur ou RH) avec un mot de passe provisoire.
// Le collègue le change ensuite avec « Mot de passe oublié ».
const props = defineProps<{ visible: boolean }>()
const emit = defineEmits<{ 'update:visible': [boolean]; cree: [utilisateur: Utilisateur] }>()

const form = reactive({ prenom: '', nom: '', email: '', telephone: '', role: 'RECRUTEUR' as 'RECRUTEUR' | 'RH', motDePasse: '' })
const afficherMdp = ref(false)
const tente = ref(false)
const envoi = ref(false)
const erreur = ref<string | null>(null)

watch(
  () => props.visible,
  (ouvert) => {
    if (!ouvert) return
    Object.assign(form, { prenom: '', nom: '', email: '', telephone: '', role: 'RECRUTEUR', motDePasse: '' })
    afficherMdp.value = false
    tente.value = false
    erreur.value = null
  },
)

// Sans caractères ambigus (0/O, 1/l/I) pour pouvoir le dicter ou le recopier.
const ALPHABET = 'abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789'
function genererMotDePasse() {
  const valeurs = crypto.getRandomValues(new Uint32Array(12))
  form.motDePasse = Array.from(valeurs, (v) => ALPHABET[v % ALPHABET.length]).join('')
  afficherMdp.value = true
}

const erreurs = computed(() => ({
  prenom: form.prenom.trim() ? '' : 'Indiquez le prénom.',
  nom: form.nom.trim() ? '' : 'Indiquez le nom.',
  email: /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim()) ? '' : 'Indiquez une adresse e-mail valide, par ex. prenom.nom@entreprise.fr.',
  motDePasse: form.motDePasse.length >= 8 ? '' : 'Au moins 8 caractères. Vous pouvez en générer un.',
}))
const visibles = computed(() => (tente.value ? erreurs.value : { prenom: '', nom: '', email: '', motDePasse: '' }))
const valide = computed(() => Object.values(erreurs.value).every((e) => !e))
const typeMdp = computed(() => (afficherMdp.value ? 'text' : 'password'))
const libelleAfficher = computed(() => (afficherMdp.value ? 'Masquer' : 'Afficher'))

async function soumettre() {
  tente.value = true
  if (!valide.value) {
    await nextTick()
    document.querySelector<HTMLElement>('.form-utilisateur [aria-invalid="true"]')?.focus()
    return
  }
  envoi.value = true
  erreur.value = null
  try {
    const u = await creerUtilisateur({
      prenom: form.prenom.trim(),
      nom: form.nom.trim(),
      email: form.email.trim(),
      telephone: form.telephone.trim() || null,
      role: form.role,
      motDePasse: form.motDePasse,
    })
    emit('cree', u)
    emit('update:visible', false)
  } catch (e) {
    erreur.value = messageErreur(e, 'Le compte n’a pas pu être créé.')
  } finally {
    envoi.value = false
  }
}
</script>

<template>
  <Dialog
    :visible="visible"
    modal
    header="Ajouter un membre de l’équipe"
    :style="{ width: 'min(520px, 95vw)' }"
    @update:visible="emit('update:visible', $event)"
  >
    <form class="form-utilisateur" novalidate @submit.prevent="soumettre">
      <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>
      <div class="ligne">
        <div class="groupe">
          <label for="u-prenom">Prénom</label>
          <input id="u-prenom" v-model="form.prenom" class="champ-u" autocomplete="off" :aria-invalid="Boolean(visibles.prenom)" aria-describedby="err-prenom" />
          <span id="err-prenom" class="err">{{ visibles.prenom }}</span>
        </div>
        <div class="groupe">
          <label for="u-nom">Nom</label>
          <input id="u-nom" v-model="form.nom" class="champ-u" autocomplete="off" :aria-invalid="Boolean(visibles.nom)" aria-describedby="err-nom" />
          <span id="err-nom" class="err">{{ visibles.nom }}</span>
        </div>
      </div>
      <div class="groupe">
          <label for="u-email">E-mail professionnel</label>
          <input id="u-email" v-model="form.email" type="email" class="champ-u" autocomplete="off" :aria-invalid="Boolean(visibles.email)" aria-describedby="err-email" />
          <span id="err-email" class="err">{{ visibles.email }}</span>
        </div>
      <label>
        Téléphone (facultatif)
        <input v-model="form.telephone" type="tel" class="champ-u" autocomplete="off" />
      </label>
      <fieldset class="roles">
        <legend>Rôle</legend>
        <label class="radio"><input v-model="form.role" type="radio" value="RECRUTEUR" /> Recruteur : gère ses offres, ses candidatures et ses entretiens</label>
        <label class="radio"><input v-model="form.role" type="radio" value="RH" /> RH : accès complet (utilisateurs, statistiques, onboardings)</label>
      </fieldset>
      <div class="bloc-mdp">
        <label for="mdp-provisoire">Mot de passe provisoire</label>
        <div class="saisie">
          <input
            id="mdp-provisoire"
            v-model="form.motDePasse"
            :type="typeMdp"
            class="champ-u"
            autocomplete="new-password"
            :aria-invalid="Boolean(visibles.motDePasse)"
            aria-describedby="err-mdp aide-mdp"
          />
          <Button type="button" :label="libelleAfficher" text severity="secondary" @click="afficherMdp = !afficherMdp" />
        </div>
        <span id="err-mdp" class="err">{{ visibles.motDePasse }}</span>
        <p id="aide-mdp" class="aide">
          Transmettez-le à la personne : elle pourra le changer avec « Mot de passe oublié ».
          <button type="button" class="lien-texte" @click="genererMotDePasse">Générer un mot de passe</button>
        </p>
      </div>
      <div class="pied">
        <Button type="button" label="Annuler" text severity="secondary" @click="emit('update:visible', false)" />
        <Button type="submit" label="Créer le compte" :loading="envoi" />
      </div>
    </form>
  </Dialog>
</template>

<style scoped>
.form-utilisateur {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.ligne {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.ligne > .groupe {
  flex: 1 1 180px;
}
.groupe,
label,
.bloc-mdp {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-weight: 600;
  font-size: 14px;
}
.groupe > label {
  display: block;
}
.champ-u {
  font: inherit;
  font-weight: 400;
  font-size: 16px;
  padding: 9px 11px;
  border: 1px solid #94a3b8;
  border-radius: 8px;
  width: 100%;
  box-sizing: border-box;
}
.champ-u[aria-invalid='true'] {
  border-color: #b42318;
}
.err {
  color: #b42318;
  font-weight: 400;
  font-size: 13px;
}
.err:empty {
  display: none;
}
.roles {
  border: 0;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
legend {
  font-weight: 600;
  font-size: 14px;
  margin-bottom: 6px;
  padding: 0;
}
.radio {
  flex-direction: row;
  align-items: flex-start;
  gap: 10px;
  font-weight: 400;
}
.radio input {
  width: 18px;
  height: 18px;
  margin: 1px 0 0;
  accent-color: #0b5c63;
  flex-shrink: 0;
}
.saisie {
  display: flex;
  gap: 6px;
}
.aide {
  margin: 0;
  font-weight: 400;
  font-size: 13px;
  color: #4a6166;
}
.lien-texte {
  border: 0;
  background: none;
  padding: 0;
  font: inherit;
  font-weight: 600;
  color: #0b5c63;
  text-decoration: underline;
  cursor: pointer;
}
.pied {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
