<script setup lang="ts">
import { changerActivationUtilisateur, changerRoleUtilisateur, listerUtilisateurs } from '@/api/utilisateur'
import DialogueNouvelUtilisateur from '@/components/rh/DialogueNouvelUtilisateur.vue'
import { useAuthStore } from '@/stores/auth'
import type { Role, Utilisateur } from '@/types'
import { messageErreur } from '@/utils/erreurs'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import Message from 'primevue/message'
import { computed, onMounted, ref } from 'vue'

// F4 — gestion des comptes par la RH : création des comptes internes, rôle, activation.
// On ne peut pas modifier son propre compte ici (pour ne pas se retirer l'accès RH).
const auth = useAuthStore()
const utilisateurs = ref<Utilisateur[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')
const erreur = ref<string | null>(null)
const annonce = ref('')
const actionId = ref<string | null>(null)

async function charger() {
  etat.value = 'chargement'
  try {
    utilisateurs.value = await listerUtilisateurs()
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
}
onMounted(charger)

function remplacer(u: Utilisateur) {
  utilisateurs.value = utilisateurs.value.map((x) => (x.id === u.id ? u : x))
}
async function action(u: Utilisateur, travail: () => Promise<Utilisateur>, message: string, parDefaut: string) {
  actionId.value = u.id
  erreur.value = null
  try {
    remplacer(await travail())
    annonce.value = message
  } catch (e) {
    erreur.value = messageErreur(e, parDefaut)
  } finally {
    actionId.value = null
  }
}

const LIBELLES_ROLE: Record<Role, string> = { RH: 'RH', RECRUTEUR: 'Recruteur', CANDIDAT: 'Candidat' }

// --- Filtres ---
const recherche = ref('')
const filtreRole = ref<'TOUS' | Role>('TOUS')
const filtres = computed(() =>
  (['TOUS', 'RH', 'RECRUTEUR', 'CANDIDAT'] as const).map((r) => ({
    valeur: r,
    libelle: `${r === 'TOUS' ? 'Tous' : r === 'CANDIDAT' ? 'Candidats' : r === 'RH' ? 'RH' : 'Recruteurs'} (${r === 'TOUS' ? utilisateurs.value.length : utilisateurs.value.filter((u) => u.role === r).length})`,
    actif: filtreRole.value === r,
    choisir: () => (filtreRole.value = r),
  })),
)

// --- Désactivation : confirmée, car la personne ne peut plus se connecter ---
const aDesactiver = ref<Utilisateur | null>(null)
const confirmationVisible = computed({
  get: () => aDesactiver.value !== null,
  set: (v: boolean) => {
    if (!v) aDesactiver.value = null
  },
})
const nomADesactiver = computed(() => (aDesactiver.value ? `${aDesactiver.value.prenom} ${aDesactiver.value.nom}` : ''))
async function confirmerDesactivation() {
  const u = aDesactiver.value
  aDesactiver.value = null
  if (u) await action(u, () => changerActivationUtilisateur(u.id, false), `Compte de ${u.prenom} ${u.nom} désactivé.`, 'Le compte n’a pas pu être désactivé.')
}

const lignes = computed(() => {
  const q = recherche.value.trim().toLowerCase()
  return utilisateurs.value
    .filter((u) => filtreRole.value === 'TOUS' || u.role === filtreRole.value)
    .filter((u) => !q || `${u.prenom} ${u.nom} ${u.email}`.toLowerCase().includes(q))
    .sort((a, b) => Number(b.actif) - Number(a.actif) || a.nom.localeCompare(b.nom, 'fr'))
    .map((u) => {
      const moi = u.id === auth.utilisateur?.id
      const interne = u.role !== 'CANDIDAT'
      return {
        id: u.id,
        nom: `${u.prenom} ${u.nom}`,
        email: u.email,
        moi,
        role: u.role,
        libelleRole: LIBELLES_ROLE[u.role],
        roleModifiable: interne && !moi,
        actif: u.actif,
        etat: u.actif ? 'Actif' : 'Désactivé',
        occupe: actionId.value === u.id,
        boutonActivation: u.actif ? 'Désactiver' : 'Réactiver',
        nomActivation: `${u.actif ? 'Désactiver' : 'Réactiver'} le compte de ${u.prenom} ${u.nom}`,
        nomRole: `Rôle de ${u.prenom} ${u.nom}`,
        changerRole: (ev: Event) => {
          const role = (ev.target as HTMLSelectElement).value as 'RH' | 'RECRUTEUR'
          void action(u, () => changerRoleUtilisateur(u.id, role), `${u.prenom} ${u.nom} est maintenant ${LIBELLES_ROLE[role]}.`, 'Le rôle n’a pas pu être modifié.')
        },
        basculer: () => {
          if (u.actif) aDesactiver.value = u
          else void action(u, () => changerActivationUtilisateur(u.id, true), `Compte de ${u.prenom} ${u.nom} réactivé.`, 'Le compte n’a pas pu être réactivé.')
        },
      }
    })
})
const aucunResultat = computed(() => etat.value === 'pret' && lignes.value.length === 0)

// --- Création ---
const dialogueCreation = ref(false)
function apresCreation(u: Utilisateur) {
  utilisateurs.value.push(u)
  annonce.value = `Compte de ${u.prenom} ${u.nom} créé.`
}
</script>

<template>
  <section class="page utilisateurs">
    <div class="entete-u">
      <div>
        <h1>Utilisateurs</h1>
        <p class="intro">Créez les comptes des recruteurs et des RH. Les candidats s’inscrivent eux-mêmes.</p>
      </div>
      <Button label="Ajouter un membre" icon="pi pi-user-plus" @click="dialogueCreation = true" />
    </div>

    <p class="visuellement-cache" role="status">{{ annonce }}</p>
    <Message v-if="erreur" severity="error" :closable="true" @close="erreur = null">{{ erreur }}</Message>

    <p v-if="etat === 'chargement'" role="status">Chargement des comptes…</p>
    <p v-else-if="etat === 'erreur'" class="alerte" role="alert">
      Les comptes n’ont pas pu être chargés.
      <button type="button" class="lien-texte" @click="charger">Réessayer</button>
    </p>

    <template v-else>
      <div class="outils">
        <label class="recherche">
          <span class="visuellement-cache">Rechercher un utilisateur</span>
          <i class="pi pi-search" aria-hidden="true" />
          <input v-model="recherche" type="search" placeholder="Nom ou e-mail" />
        </label>
        <div class="filtres" role="group" aria-label="Filtrer par rôle">
          <button v-for="f in filtres" :key="f.valeur" type="button" :aria-pressed="f.actif" @click="f.choisir">{{ f.libelle }}</button>
        </div>
      </div>

      <p v-if="aucunResultat" class="vide">Aucun compte ne correspond.</p>
      <div v-else class="table-defile">
        <table>
          <thead>
            <tr>
              <th scope="col">Nom</th>
              <th scope="col">Rôle</th>
              <th scope="col">État</th>
              <th scope="col"><span class="visuellement-cache">Actions</span></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="l in lignes" :key="l.id" :class="{ inactif: !l.actif }">
              <td>
                <span class="nom">{{ l.nom }}</span>
                <span v-if="l.moi" class="vous">Vous</span>
                <span class="email">{{ l.email }}</span>
              </td>
              <td>
                <select v-if="l.roleModifiable" :value="l.role" :aria-label="l.nomRole" :disabled="l.occupe" class="select-role" @change="l.changerRole">
                  <option value="RECRUTEUR">Recruteur</option>
                  <option value="RH">RH</option>
                </select>
                <span v-else>{{ l.libelleRole }}</span>
              </td>
              <td>
                <span class="etat" :class="{ 'etat-off': !l.actif }">{{ l.etat }}</span>
              </td>
              <td class="cellule-action">
                <Button
                  v-if="!l.moi"
                  :label="l.boutonActivation"
                  :aria-label="l.nomActivation"
                  :severity="l.actif ? 'secondary' : undefined"
                  :outlined="l.actif"
                  size="small"
                  :loading="l.occupe"
                  @click="l.basculer"
                />
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </template>

    <DialogueNouvelUtilisateur v-model:visible="dialogueCreation" @cree="apresCreation" />

    <Dialog v-model:visible="confirmationVisible" modal header="Désactiver le compte ?" :style="{ width: 'min(440px, 95vw)' }">
      <p class="confirmation">
        <strong>{{ nomADesactiver }}</strong> ne pourra plus se connecter. Ses données sont conservées et vous pourrez réactiver le compte à tout moment.
      </p>
      <template #footer>
        <Button label="Annuler" text severity="secondary" @click="confirmationVisible = false" />
        <Button label="Désactiver" severity="danger" @click="confirmerDesactivation" />
      </template>
    </Dialog>
  </section>
</template>

<style scoped>
.utilisateurs {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.entete-u {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: flex-end;
  gap: 12px;
}
h1 {
  margin: 0;
}
.intro {
  margin: 4px 0 0;
  color: #4a6166;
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
.outils {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
}
.recherche {
  position: relative;
  flex: 1 1 240px;
  max-width: 360px;
}
.recherche i {
  position: absolute;
  left: 12px;
  top: 50%;
  transform: translateY(-50%);
  color: #6b7f82;
}
.recherche input {
  width: 100%;
  box-sizing: border-box;
  min-height: 42px;
  padding: 8px 12px 8px 36px;
  font: inherit;
  font-size: 16px;
  border: 1px solid #7f9a9b;
  border-radius: 8px;
}
.filtres {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.filtres button {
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
.filtres button[aria-pressed='true'] {
  background: #0b5c63;
  border-color: #0b5c63;
  color: #fff;
}
.filtres button:focus-visible,
.select-role:focus-visible {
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
.table-defile {
  position: relative;
  overflow-x: auto;
  background: #fff;
  border: 1px solid var(--p-trait-leger);
  border-radius: var(--p-rayon-surface);
  box-shadow: var(--p-ombre);
}
table {
  width: 100%;
  border-collapse: collapse;
  min-width: 560px;
}
th {
  text-align: left;
  font-size: 13px;
  font-weight: 600;
  color: #4a6166;
  padding: 10px 16px;
  border-bottom: 1px solid #d3dedc;
}
td {
  padding: 12px 16px;
  border-bottom: 1px solid #eef2f1;
  vertical-align: middle;
}
tbody tr:last-child td {
  border-bottom: 0;
}
.inactif .nom,
.inactif .email {
  color: #6b7f82;
}
.nom {
  font-weight: 600;
}
.email {
  display: block;
  font-size: 14px;
  color: #4a6166;
}
.vous {
  margin-left: 8px;
  font-size: 12px;
  font-weight: 700;
  padding: 1px 6px;
  border-radius: 6px;
  background: #e1eeec;
  color: #0b5c63;
}
.select-role {
  min-height: 38px;
  font: inherit;
  font-size: 14px;
  padding: 0 8px;
  border: 1px solid #7f9a9b;
  border-radius: 8px;
  background: #fff;
}
.etat {
  font-size: 13px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 6px;
  background: #ddf0e3;
  color: #1e6b42;
}
.etat-off {
  background: #eef2f1;
  color: #4a6166;
}
.cellule-action {
  text-align: right;
  white-space: nowrap;
}
/* Sur téléphone, chaque compte devient une carte (pas de défilement horizontal). */
@media (max-width: 640px) {
  table {
    min-width: 0;
  }
  thead {
    position: absolute;
    width: 1px;
    height: 1px;
    overflow: hidden;
    clip: rect(0 0 0 0);
  }
  tbody tr {
    display: grid;
    grid-template-columns: 1fr auto;
    gap: 8px 12px;
    padding: 14px 16px;
    border-bottom: 1px solid #eef2f1;
  }
  tbody td {
    padding: 0;
    border: 0;
  }
  tbody td:first-child {
    grid-column: 1 / -1;
  }
  .cellule-action {
    grid-column: 1 / -1;
    text-align: left;
  }
}
.confirmation {
  margin: 0;
  line-height: 1.5;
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
