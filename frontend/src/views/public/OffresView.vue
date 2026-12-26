<script setup lang="ts">
import { rechercherOffresPubliques } from '@/api/offre'
import type { Offre, TypeContrat } from '@/types'
import { depuis } from '@/utils/dates'
import { fourchetteSalaire, LIBELLES_CONTRAT } from '@/utils/offres'
import axios from 'axios'
import InputText from 'primevue/inputtext'
import Select from 'primevue/select'
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'

type FiltreContrat = '' | TypeContrat

const lieu = ref('')
const motCle = ref('')
const typeContrat = ref<FiltreContrat>('')
const page = ref(0)
const taille = 10

const offres = ref<Offre[]>([])
const totalPages = ref(0)
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')

const optionsContrat = [
  { label: 'Tous les contrats', value: '' as FiltreContrat },
  { label: 'CDI', value: 'CDI' as FiltreContrat },
  { label: 'CDD', value: 'CDD' as FiltreContrat },
  { label: 'Alternance', value: 'ALTERNANCE' as FiltreContrat },
  { label: 'Stage', value: 'STAGE' as FiltreContrat },
  { label: 'Freelance', value: 'FREELANCE' as FiltreContrat },
]

async function charger() {
  etat.value = 'chargement'
  try {
    const reponse = await rechercherOffresPubliques({
      lieu: lieu.value.trim() || undefined,
      motCle: motCle.value.trim() || undefined,
      typeContrat: typeContrat.value || undefined,
      page: page.value,
      size: taille,
    })
    offres.value = reponse.content
    totalPages.value = reponse.totalPages
    etat.value = 'pret'
  } catch (e) {
    etat.value = 'erreur'
    if (axios.isAxiosError(e) && e.code === 'ERR_NETWORK') {
      // Backend éteint : message explicite dans le template via erreur réseau
    }
  }
}

void charger()

function pagePrecedente() {
  if (page.value > 0) {
    page.value -= 1
    void charger()
  }
}

function pageSuivante() {
  if (page.value < totalPages.value - 1) {
    page.value += 1
    void charger()
  }
}

function relancerRecherche() {
  page.value = 0
  void charger()
}

const lignes = computed(() =>
  offres.value.map((o) => ({
    id: o.id,
    titre: o.titre,
    lieu: o.lieu,
    contrat: [LIBELLES_CONTRAT[o.typeContrat], fourchetteSalaire(o)].filter(Boolean).join(' · '),
    date: o.publieeLe ? depuis(o.publieeLe) : '',
    lien: { name: 'offre-detail', params: { id: o.id } },
  })),
)

const chargement = computed(() => etat.value === 'chargement')
const erreur = computed(() => etat.value === 'erreur')
const vide = computed(() => etat.value === 'pret' && lignes.value.length === 0)
const paginationVisible = computed(() => etat.value === 'pret' && totalPages.value > 1)
</script>

<template>
  <section class="conteneur page-offres" aria-labelledby="titre-offres">
    <header class="entete-page">
      <h1 id="titre-offres">Offres publiées</h1>
      <p>Recherchez par lieu ou mot-clé, puis ouvrez une fiche pour postuler.</p>
    </header>

    <form class="recherche" @submit.prevent="relancerRecherche">
      <label>
        Lieu
        <InputText v-model="lieu" placeholder="Ex. Paris, remote…" />
      </label>
      <label>
        Mot-clé
        <InputText v-model="motCle" placeholder="Titre, compétence…" />
      </label>
      <label>
        Type de contrat
        <Select v-model="typeContrat" :options="optionsContrat" option-label="label" option-value="value" />
      </label>
      <button type="submit" class="btn btn-or">Rechercher</button>
    </form>

    <div v-if="chargement" class="squelette" role="status" aria-label="Chargement des offres">
      <span v-for="n in 5" :key="n" />
    </div>

    <p v-else-if="erreur" class="message" role="alert">
      Impossible de joindre l’API. Démarrez le backend sur le port 8080, puis
      <button type="button" class="lien-bouton" @click="charger">réessayez</button>.
    </p>

    <p v-else-if="vide" class="message">Aucune offre ne correspond à votre recherche.</p>

    <ul v-else class="liste" aria-live="polite">
      <li v-for="offre in lignes" :key="offre.id">
        <RouterLink :to="offre.lien">
          <strong>{{ offre.titre }}</strong>
          <span>{{ offre.lieu }}</span>
          <span>{{ offre.contrat }}</span>
          <span class="date">{{ offre.date }}</span>
          <i class="pi pi-chevron-right fleche" aria-hidden="true" />
        </RouterLink>
      </li>
    </ul>

    <nav v-if="paginationVisible" class="pagination" aria-label="Pagination des offres">
      <button type="button" class="btn btn-contour sombre" :disabled="page === 0" @click="pagePrecedente">
        Précédent
      </button>
      <span>Page {{ page + 1 }} / {{ totalPages }}</span>
      <button
        type="button"
        class="btn btn-contour sombre"
        :disabled="page >= totalPages - 1"
        @click="pageSuivante"
      >
        Suivant
      </button>
    </nav>
  </section>
</template>

<style scoped>
.page-offres {
  display: flex;
  flex-direction: column;
  gap: 24px;
  padding-block: clamp(24px, 4vw, 48px);
}
.entete-page p {
  margin: 8px 0 0;
  color: var(--texte-doux);
  max-width: 58ch;
}
.recherche {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 16px;
  align-items: end;
  padding: 20px;
  border-radius: 14px;
  background: var(--brume);
}
.recherche label {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-weight: 600;
  font-size: 14px;
}
.liste {
  list-style: none;
  margin: 0;
  padding: 0;
  border-top: 1px solid var(--trait);
}
.liste a {
  display: grid;
  grid-template-columns: minmax(0, 3fr) minmax(0, 1fr) minmax(0, 1.4fr) minmax(0, 1fr) 20px;
  gap: 6px 24px;
  align-items: center;
  padding: 22px 8px;
  border-bottom: 1px solid var(--trait);
  color: var(--texte);
  text-decoration: none;
}
.liste a:hover {
  background: var(--brume);
}
strong {
  font: 650 20px/1.2 var(--titre);
}
.date {
  color: var(--texte-doux);
  font-size: 15px;
}
.fleche {
  color: var(--lien);
}
.squelette {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.squelette span {
  height: 56px;
  border-radius: 8px;
  background: var(--brume);
}
.message {
  margin: 0;
  padding: 24px;
  border-radius: 14px;
  background: var(--brume);
}
.lien-bouton {
  border: 0;
  padding: 0;
  background: none;
  color: var(--lien);
  font: inherit;
  text-decoration: underline;
  cursor: pointer;
}
.pagination {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px;
}
.pagination .sombre {
  color: var(--texte);
  border-color: var(--trait);
}
@media (max-width: 760px) {
  .liste a {
    grid-template-columns: minmax(0, 1fr) 20px;
    gap: 2px 12px;
  }
  .fleche {
    grid-row: 1 / 5;
    grid-column: 2;
  }
}
</style>