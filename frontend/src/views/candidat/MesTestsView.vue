<script setup lang="ts">
import { mesTests } from '@/api/passage'
import PastilleStatut from '@/components/ui/PastilleStatut.vue'
import type { PassageTest } from '@/types'
import { LIBELLES_STATUT_PASSAGE } from '@/utils/passages'
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'

const tests = ref<PassageTest[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')

onMounted(async () => {
  try {
    tests.value = await mesTests()
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
})

function peutPasser(p: PassageTest) {
  return p.statut === 'ENVOYE' || p.statut === 'EN_COURS'
}

const TONS: Record<PassageTest['statut'], 'encours' | 'selection' | 'valide' | 'refus'> = {
  ENVOYE: 'encours',
  EN_COURS: 'selection',
  TERMINE: 'valide',
  EXPIRE: 'refus',
}
const formatLimite = new Intl.DateTimeFormat('fr-FR', { weekday: 'long', day: 'numeric', month: 'long', hour: '2-digit', minute: '2-digit' })
const versLigne = (t: PassageTest) => ({
  id: t.id,
  titre: t.testTitre,
  offre: t.offreTitre ?? '',
  duree: `${t.dureeMinutes} min`,
  statut: LIBELLES_STATUT_PASSAGE[t.statut],
  ton: TONS[t.statut],
  limite: peutPasser(t) ? `À passer avant le ${formatLimite.format(new Date(t.dateLimite))}` : '',
  lien: { name: 'passer-test', params: { id: t.id } },
  action: t.statut === 'EN_COURS' ? 'Reprendre le test' : 'Passer le test',
  passable: peutPasser(t),
})
const aPasser = computed(() => tests.value.filter(peutPasser).map(versLigne))
const termines = computed(() => tests.value.filter((t) => !peutPasser(t)).map(versLigne))
const resume = computed(() =>
  aPasser.value.length === 0
    ? 'Aucun test à passer pour l’instant. Les recruteurs vous en enverront selon les offres.'
    : aPasser.value.length === 1
      ? 'Un test vous attend. Le chronomètre démarre seulement quand vous l’ouvrez.'
      : `${aPasser.value.length} tests vous attendent. Le chronomètre démarre seulement quand vous ouvrez un test.`,
)
</script>

<template>
  <section class="page">
    <div class="tete-page">
      <div>
        <h1>Mes tests</h1>
        <p>{{ resume }}</p>
      </div>
    </div>

    <p v-if="etat === 'chargement'" role="status">Chargement de vos tests…</p>
    <p v-else-if="etat === 'erreur'" class="etat-vide" role="alert"><strong>Vos tests n’ont pas pu être chargés.</strong> Rechargez la page dans quelques instants.</p>
    <div v-else-if="tests.length === 0" class="etat-vide">
      <strong>Aucun test pour le moment.</strong>
      <p>Quand un recruteur vous enverra un test, il apparaîtra ici avec sa date limite.</p>
    </div>

    <template v-else>
      <section v-if="aPasser.length" class="surface bloc" aria-labelledby="titre-a-passer">
        <h2 id="titre-a-passer">À passer</h2>
        <ul class="liste">
          <li v-for="t in aPasser" :key="t.id">
            <span class="icone" aria-hidden="true"><i class="pi pi-list-check" /></span>
            <div class="texte">
              <strong>{{ t.titre }}</strong>
              <span>{{ t.offre }} · {{ t.duree }}</span>
              <span class="limite">{{ t.limite }}</span>
            </div>
            <PastilleStatut :ton="t.ton" :libelle="t.statut" />
            <RouterLink :to="t.lien" class="bouton">{{ t.action }}</RouterLink>
          </li>
        </ul>
      </section>

      <section v-if="termines.length" class="surface bloc" aria-labelledby="titre-termines">
        <h2 id="titre-termines">Tests passés</h2>
        <ul class="liste">
          <li v-for="t in termines" :key="t.id">
            <span class="icone icone-fait" aria-hidden="true"><i class="pi pi-check" /></span>
            <div class="texte">
              <strong>{{ t.titre }}</strong>
              <span>{{ t.offre }}</span>
            </div>
            <PastilleStatut :ton="t.ton" :libelle="t.statut" />
          </li>
        </ul>
      </section>
    </template>
  </section>
</template>

<style scoped>
.bloc {
  margin-bottom: 24px;
}
.bloc h2 {
  font-size: 20px;
}
.liste {
  list-style: none;
  margin: 0;
  padding: 0;
}
.liste li {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px 16px;
  padding: 18px 0;
  border-top: 1px solid var(--p-trait);
}
.icone {
  width: 44px;
  height: 44px;
  flex-shrink: 0;
  border-radius: 12px;
  display: grid;
  place-items: center;
  background: var(--p-teinte);
  color: var(--p-petrole);
}
.icone-fait {
  background: #ddf0e3;
  color: #1e6b42;
}
.texte {
  flex: 1 1 260px;
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.texte strong {
  font-size: 17px;
}
.texte span {
  color: var(--p-texte-doux);
}
.limite {
  font-weight: 600;
  color: #744e00 !important;
}
</style>
