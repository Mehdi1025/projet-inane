<script setup lang="ts">
import { annulerEntretien, calendrierEntretiens } from '@/api/entretien'
import PastilleStatut from '@/components/ui/PastilleStatut.vue'
import type { Entretien } from '@/types'
import { messageErreur } from '@/utils/erreurs'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import Message from 'primevue/message'
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'

// Calendrier des entretiens des 60 prochains jours, regroupés par jour.
const entretiens = ref<Entretien[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')
const erreur = ref<string | null>(null)
const annonce = ref('')

async function charger() {
  const du = new Date().toISOString()
  const au = new Date(Date.now() + 60 * 24 * 3600 * 1000).toISOString()
  try {
    entretiens.value = await calendrierEntretiens(du, au)
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
}
onMounted(() => void charger())

// Annuler prévient le candidat : on confirme d'abord.
const aAnnuler = ref<Entretien | null>(null)
const enCours = ref<string | null>(null)
const confirmationVisible = computed({
  get: () => aAnnuler.value !== null,
  set: (v: boolean) => {
    if (!v) aAnnuler.value = null
  },
})
async function confirmerAnnulation() {
  const e = aAnnuler.value
  aAnnuler.value = null
  if (!e) return
  enCours.value = e.id
  erreur.value = null
  try {
    await annulerEntretien(e.id)
    annonce.value = `Entretien avec ${e.candidatNom} annulé.`
    await charger()
  } catch (err) {
    erreur.value = messageErreur(err, 'L’entretien n’a pas pu être annulé.')
  } finally {
    enCours.value = null
  }
}

const LIBELLES: Record<Entretien['statut'], string> = { PLANIFIE: 'Planifié', TERMINE: 'Terminé', ANNULE: 'Annulé' }
const TONS: Record<Entretien['statut'], 'encours' | 'valide' | 'refus'> = { PLANIFIE: 'encours', TERMINE: 'valide', ANNULE: 'refus' }
const fJour = new Intl.DateTimeFormat('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' })
const fNum = new Intl.DateTimeFormat('fr-FR', { day: 'numeric' })
const fMois = new Intl.DateTimeFormat('fr-FR', { month: 'short' })
const fHeure = new Intl.DateTimeFormat('fr-FR', { hour: '2-digit', minute: '2-digit' })
const cleJour = (iso: string) => new Date(iso).toLocaleDateString('fr-CA')

const jours = computed(() => {
  const groupes = new Map<string, Entretien[]>()
  for (const e of [...entretiens.value].sort((a, b) => a.debut.localeCompare(b.debut))) {
    const k = cleJour(e.debut)
    groupes.set(k, [...(groupes.get(k) ?? []), e])
  }
  const aujourdhui = cleJour(new Date().toISOString())
  return [...groupes.entries()].map(([k, liste]) => {
    const d = new Date(liste[0]!.debut)
    const libelle = fJour.format(d)
    return {
      cle: k,
      titre: k === aujourdhui ? `Aujourd’hui, ${libelle}` : libelle.charAt(0).toUpperCase() + libelle.slice(1),
      num: fNum.format(d),
      mois: fMois.format(d),
      entretiens: liste.map((e) => ({
        id: e.id,
        nom: e.candidatNom,
        initiales: e.candidatNom.split(' ').map((m) => m.charAt(0)).join('').slice(0, 2).toUpperCase(),
        offre: e.offreTitre,
        heure: `${fHeure.format(new Date(e.debut))} – ${fHeure.format(new Date(e.fin))}`,
        duree: `${e.dureeMinutes} min`,
        lieu: e.lieu,
        visio: e.lienVisio,
        statut: LIBELLES[e.statut],
        ton: TONS[e.statut],
        annulable: e.statut === 'PLANIFIE',
        occupe: enCours.value === e.id,
        nomAnnuler: `Annuler l’entretien avec ${e.candidatNom}`,
        annuler: () => (aAnnuler.value = e),
      })),
    }
  })
})
const planifies = computed(() => entretiens.value.filter((e) => e.statut === 'PLANIFIE').length)
const resume = computed(() =>
  planifies.value === 0
    ? 'Aucun entretien prévu sur les 60 prochains jours.'
    : `${planifies.value} entretien${planifies.value > 1 ? 's' : ''} prévu${planifies.value > 1 ? 's' : ''} sur les 60 prochains jours.`,
)
</script>

<template>
  <section class="page">
    <div class="tete-page">
      <div>
        <h1>Entretiens</h1>
        <p>{{ resume }}</p>
      </div>
      <RouterLink :to="{ name: 'candidatures-recruteur' }" class="bouton"><i class="pi pi-calendar-plus" aria-hidden="true" /> Planifier depuis une candidature</RouterLink>
    </div>

    <p class="visuellement-cache" role="status">{{ annonce }}</p>
    <Message v-if="erreur" severity="error" :closable="true" @close="erreur = null">{{ erreur }}</Message>

    <p v-if="etat === 'chargement'" role="status">Chargement du calendrier…</p>
    <p v-else-if="etat === 'erreur'" class="etat-vide" role="alert">
      <strong>Le calendrier n’a pas pu être chargé.</strong>
      <button type="button" class="lien" @click="charger">Réessayer</button>
    </p>
    <div v-else-if="jours.length === 0" class="etat-vide">
      <strong>Aucun entretien sur cette période.</strong>
      <p>Ouvrez une candidature au stade « En cours d’examen » pour proposer un créneau.</p>
    </div>

    <div v-else class="jours">
      <section v-for="j in jours" :key="j.cle" class="surface jour" :aria-labelledby="`jour-${j.cle}`">
        <h2 :id="`jour-${j.cle}`">{{ j.titre }}</h2>
        <ul>
          <li v-for="e in j.entretiens" :key="e.id">
            <span class="date" aria-hidden="true"><strong>{{ j.num }}</strong>{{ j.mois }}</span>
            <span class="avatar" aria-hidden="true">{{ e.initiales }}</span>
            <div class="qui">
              <strong>{{ e.nom }}</strong>
              <span>{{ e.offre }}</span>
            </div>
            <div class="quand">
              <strong>{{ e.heure }}</strong>
              <span v-if="e.visio"><a :href="e.visio" target="_blank" rel="noopener">Rejoindre la visio</a></span>
              <span v-else-if="e.lieu">{{ e.lieu }}</span>
            </div>
            <PastilleStatut :ton="e.ton" :libelle="e.statut" />
            <Button v-if="e.annulable" label="Annuler" severity="danger" text :aria-label="e.nomAnnuler" :loading="e.occupe" @click="e.annuler" />
          </li>
        </ul>
      </section>
    </div>

    <Dialog v-model:visible="confirmationVisible" modal header="Annuler l’entretien ?" :style="{ width: 'min(460px, 95vw)' }">
      <p class="confirmation">
        L’entretien avec <strong>{{ aAnnuler?.candidatNom }}</strong> sera annulé et le candidat en sera informé.
      </p>
      <template #footer>
        <Button label="Garder l’entretien" text severity="secondary" @click="confirmationVisible = false" />
        <Button label="Annuler l’entretien" severity="danger" @click="confirmerAnnulation" />
      </template>
    </Dialog>
  </section>
</template>

<style scoped>
.jours {
  display: flex;
  flex-direction: column;
  gap: 20px;
}
.jour h2 {
  margin: 0 0 4px !important;
  font-size: 18px;
}
.jour ul {
  list-style: none;
  margin: 0;
  padding: 0;
}
.jour li {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px 18px;
  padding: 16px 0;
  border-top: 1px solid var(--p-trait);
}
.jour li:first-child {
  border-top: 0;
}
.date {
  width: 48px;
  display: flex;
  flex-direction: column;
  align-items: center;
  line-height: 1.1;
  color: var(--p-texte-doux);
  font-size: 14px;
}
.date strong {
  font: 650 24px var(--p-police-titre);
  color: var(--p-texte);
}
.avatar {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--p-teinte);
  color: var(--p-petrole);
  font: 650 15px var(--p-police-titre);
}
.qui,
.quand {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.qui {
  flex: 1 1 200px;
}
.quand {
  flex: 0 1 200px;
}
.qui span,
.quand span {
  color: var(--p-texte-doux);
}
.quand a {
  font-weight: 600;
  text-decoration: underline;
  text-underline-offset: 3px;
}
.confirmation {
  margin: 0;
  line-height: 1.55;
}
</style>
