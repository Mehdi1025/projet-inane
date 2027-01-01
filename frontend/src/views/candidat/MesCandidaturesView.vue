<script setup lang="ts">
import { mesCandidatures } from '@/api/candidature'
import type { Candidature } from '@/types'
import FriseParcours from '@/components/ui/FriseParcours.vue'
import PastilleStatut from '@/components/ui/PastilleStatut.vue'
import { useAuthStore } from '@/stores/auth'
import { LIBELLES_STATUT_CANDIDAT, parcoursCandidature, TONS_STATUT_CANDIDATURE } from '@/utils/candidatures'
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'

const candidatures = ref<Candidature[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')

async function charger() {
  etat.value = 'chargement'
  try {
    candidatures.value = await mesCandidatures()
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
}

onMounted(() => void charger())

const auth = useAuthStore()
const dateLongue = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'long' })

// Candidature mise en avant : la plus avancée parmi celles qui sont encore en cours.
const RANG: Record<Candidature['statut'], number> = { ENTRETIEN: 3, EN_COURS: 2, RECUE: 1, ACCEPTEE: 0, REJETEE: -1, RETIREE: -2 }
const triees = computed(() =>
  [...candidatures.value].sort((a, b) => RANG[b.statut] - RANG[a.statut] || b.createdAt.localeCompare(a.createdAt)),
)
const versLigne = (c: Candidature) => ({
  id: c.id,
  titre: c.offreTitre,
  statut: LIBELLES_STATUT_CANDIDAT[c.statut],
  ton: TONS_STATUT_CANDIDATURE[c.statut],
  envoyee: `Envoyée le ${dateLongue.format(new Date(c.createdAt))}`,
  etapes: parcoursCandidature(c.statut),
  lienDetail: { name: 'detail-candidature', params: { id: c.id } },
  libelleLien: `Voir le détail de la candidature « ${c.offreTitre} »`,
})
const vedette = computed(() => {
  const c = triees.value[0]
  return c && RANG[c.statut] > 0 ? versLigne(c) : null
})
const autres = computed(() => (vedette.value ? triees.value.slice(1) : triees.value).map(versLigne))

const enCours = computed(() => candidatures.value.filter((c) => RANG[c.statut] > 0).length)
const salutation = computed(() => `Bonjour ${auth.utilisateur?.prenom ?? ''}`.trim())
const resume = computed(() => {
  if (candidatures.value.length === 0) return 'Vos candidatures apparaîtront ici dès votre premier envoi.'
  if (enCours.value === 0) return 'Aucune candidature en cours. De nouvelles offres sont publiées chaque semaine.'
  return enCours.value === 1 ? 'Une candidature est en cours. Voici où elle en est.' : `${enCours.value} candidatures sont en cours. Voici où elles en sont.`
})
const titreAutres = computed(() => (vedette.value ? 'Autres candidatures' : 'Vos candidatures'))

const chargement = computed(() => etat.value === 'chargement')
const vide = computed(() => etat.value === 'pret' && candidatures.value.length === 0)

</script>

<template>
  <section class="page">
    <div class="tete-page">
      <div>
        <h1>{{ salutation }}</h1>
        <p>{{ resume }}</p>
      </div>
      <RouterLink :to="{ name: 'offres' }" class="bouton bouton-secondaire"><i class="pi pi-search" aria-hidden="true" /> Voir les offres</RouterLink>
    </div>

    <div v-if="chargement" class="squelette" role="status" aria-label="Chargement de vos candidatures"><span /><span /></div>

    <p v-else-if="etat === 'erreur'" class="etat-vide" role="alert">
      <strong>Vos candidatures n’ont pas pu être chargées.</strong>
      <button type="button" class="lien" @click="charger">Réessayer</button>
    </p>

    <div v-else-if="vide" class="etat-vide">
      <strong>Vous n’avez pas encore postulé.</strong>
      <p>Choisissez une offre : vous suivrez ici chaque étape, du dépôt du CV jusqu’à la réponse.</p>
      <RouterLink :to="{ name: 'offres' }" class="bouton">Parcourir les offres</RouterLink>
    </div>

    <template v-else>
      <article v-if="vedette" class="vedette">
        <div class="vedette-haut">
          <div>
            <h2>{{ vedette.titre }}</h2>
            <p>{{ vedette.envoyee }} · {{ vedette.statut }}</p>
          </div>
          <RouterLink :to="vedette.lienDetail" class="bouton bouton-or" :aria-label="vedette.libelleLien">Voir le détail</RouterLink>
        </div>
        <FriseParcours :etapes="vedette.etapes" sombre />
      </article>

      <section v-if="autres.length" class="surface autres" aria-labelledby="titre-autres">
        <h2 id="titre-autres">{{ titreAutres }}</h2>
        <ul class="liste">
          <li v-for="ligne in autres" :key="ligne.id">
            <div class="ligne-haut">
              <div>
                <RouterLink :to="ligne.lienDetail" class="titre">{{ ligne.titre }}</RouterLink>
                <p class="date">{{ ligne.envoyee }}</p>
              </div>
              <PastilleStatut :ton="ligne.ton" :libelle="ligne.statut" />
            </div>
            <FriseParcours :etapes="ligne.etapes" compacte />
          </li>
        </ul>
      </section>
    </template>
  </section>
</template>

<style scoped>
.vedette {
  display: flex;
  flex-direction: column;
  gap: 32px;
  margin-bottom: 28px;
  padding: clamp(22px, 3vw, 40px);
  border-radius: var(--p-rayon-surface);
  background: var(--p-nuit);
  color: #fff;
}
.vedette-haut {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
}
.vedette h2 {
  margin: 0;
  color: #fff;
  font-size: clamp(24px, 2.6vw, 30px);
}
.vedette p {
  margin: 6px 0 0;
  color: #c4dcdc;
  font-size: 17px;
}
.autres h2 {
  font-size: 22px;
}
.liste {
  list-style: none;
  margin: 0;
  padding: 0;
}
.liste li {
  display: flex;
  flex-direction: column;
  gap: 18px;
  padding: 22px 0;
  border-top: 1px solid var(--p-trait);
}
.ligne-haut {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}
.titre {
  font: 650 19px var(--p-police-titre);
  color: var(--p-texte);
}
.titre:hover {
  color: var(--p-petrole);
  text-decoration: underline;
}
.date {
  margin: 2px 0 0;
  color: var(--p-texte-doux);
}
.squelette {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.squelette span {
  height: 160px;
  border-radius: var(--p-rayon-surface);
  background: #e3ebea;
}
</style>
