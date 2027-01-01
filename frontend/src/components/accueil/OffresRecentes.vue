<script setup lang="ts">
import { rechercherOffresPubliques } from '@/api/offre'
import type { Offre, TypeContrat } from '@/types'
import { depuis } from '@/utils/dates'
import { fourchetteSalaire, LIBELLES_CONTRAT } from '@/utils/offres'
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'

type Filtre = 'TOUTES' | TypeContrat
const FILTRES: { valeur: Filtre; libelle: string }[] = [
  { valeur: 'TOUTES', libelle: 'Toutes' },
  { valeur: 'CDI', libelle: 'CDI' },
  { valeur: 'CDD', libelle: 'CDD' },
  { valeur: 'ALTERNANCE', libelle: 'Alternance' },
  { valeur: 'STAGE', libelle: 'Stage' },
]

const offres = ref<Offre[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')
const filtre = ref<Filtre>('TOUTES')

// Le filtre est appliqué par l'API (paramètre typeContrat de /api/offres/publiques).
async function charger() {
  etat.value = 'chargement'
  try {
    const typeContrat = filtre.value === 'TOUTES' ? undefined : filtre.value
    const page = await rechercherOffresPubliques({ typeContrat, size: 6 })
    offres.value = page.content
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
}
onMounted(charger)

function choisir(valeur: Filtre) {
  if (valeur === filtre.value) return
  filtre.value = valeur
  void charger()
}

// Tout ce qui est affiché est préparé ici : le template ne fait aucun calcul.
const boutons = computed(() =>
  FILTRES.map((f) => ({ ...f, actif: f.valeur === filtre.value, choisir: () => choisir(f.valeur) })),
)
const lignes = computed(() =>
  offres.value.map((o) => ({
    id: o.id,
    titre: o.titre,
    lieu: o.lieu,
    contrat: [LIBELLES_CONTRAT[o.typeContrat], fourchetteSalaire(o)].filter(Boolean).join(', '),
    date: o.publieeLe ? depuis(o.publieeLe) : '',
    lien: { name: 'offre-detail', params: { id: o.id } },
  })),
)
const chargement = computed(() => etat.value === 'chargement')
const erreur = computed(() => etat.value === 'erreur')
const vide = computed(() => etat.value === 'pret' && lignes.value.length === 0)
const messageVide = computed(() =>
  filtre.value === 'TOUTES'
    ? 'Aucune offre publiée pour le moment.'
    : `Aucune offre en ${LIBELLES_CONTRAT[filtre.value]} pour le moment.`,
)
</script>

<template>
  <section id="offres" class="conteneur offres" aria-labelledby="titre-offres">
    <div class="titre">
      <h2 id="titre-offres">Dernières offres</h2>
      <div class="filtres" role="group" aria-label="Filtrer par type de contrat">
        <button v-for="b in boutons" :key="b.valeur" type="button" :aria-pressed="b.actif" @click="b.choisir">
          {{ b.libelle }}
        </button>
      </div>
    </div>

    <div v-if="chargement" class="squelette" role="status" aria-label="Chargement des offres">
      <span v-for="n in 4" :key="n" />
    </div>

    <p v-else-if="erreur" class="message" role="alert">
      Les offres n’ont pas pu être chargées. Vérifiez votre connexion, puis
      <button type="button" class="lien-bouton" @click="charger">réessayez</button>.
    </p>

    <p v-else-if="vide" class="message">
      {{ messageVide }}
    </p>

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

    <RouterLink :to="{ name: 'offres' }" class="tout">Voir toutes les offres</RouterLink>
  </section>
</template>

<style scoped>
.offres { padding-block: clamp(48px, 8vw, 80px); display: flex; flex-direction: column; gap: 20px; }
.titre { display: flex; flex-wrap: wrap; gap: 16px; justify-content: space-between; align-items: center; }
.filtres { display: flex; flex-wrap: wrap; gap: 8px; }
.filtres button {
  min-height: 44px; padding: 0 16px; border-radius: 22px; border: 1px solid var(--trait);
  background: var(--surface); color: var(--texte); font: 600 15px 'Figtree Variable', Figtree, sans-serif; cursor: pointer;
}
.filtres button[aria-pressed='true'] { background: var(--petrole); border-color: var(--petrole); color: #fff; }
.liste { list-style: none; margin: 0; padding: 0; border-top: 1px solid var(--texte-doux); }
.liste a {
  display: grid; grid-template-columns: minmax(0, 3fr) minmax(0, 1fr) minmax(0, 1.4fr) minmax(0, 1fr) 20px;
  gap: 6px 24px; align-items: center; padding: 22px 8px; border-bottom: 1px solid var(--trait);
  color: var(--texte); text-decoration: none;
}
.liste a:hover { background: var(--brume); }
strong { font: 650 22px/1.2 var(--titre); }
.date { color: var(--texte-doux); font-size: 15px; }
.fleche { color: var(--lien); }
.squelette { display: flex; flex-direction: column; gap: 12px; }
.squelette span { height: 56px; border-radius: 8px; background: var(--brume); }
.message { margin: 0; padding: 24px; border-radius: 14px; background: var(--brume); }
.message a { text-decoration: underline; }
.lien-bouton { border: 0; padding: 0; background: none; color: var(--lien); font: inherit; text-decoration: underline; cursor: pointer; }
.tout { align-self: flex-start; font-weight: 650; text-decoration: underline; min-height: 44px; display: inline-flex; align-items: center; }
@media (max-width: 760px) {
  .liste a { grid-template-columns: minmax(0, 1fr) 20px; gap: 2px 12px; }
  .fleche { grid-row: 1 / 5; grid-column: 2; }
}
</style>
