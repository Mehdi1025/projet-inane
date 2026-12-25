<script setup lang="ts">
// Les cinq étapes du parcours, dans l'ordre du cahier des charges.
const etapes = [
  { titre: 'Candidature', detail: 'CV et lettre en 5 minutes' },
  { titre: 'Test', detail: '20 questions, corrigées aussitôt' },
  { titre: 'Entretien', detail: '45 minutes, en visio ou sur place' },
  { titre: 'Décision', detail: 'Notifiée sous 6 jours' },
  { titre: 'Intégration', detail: 'Un mentor dès le premier jour' },
].map((etape, i, liste) => ({ ...etape, premiere: i === 0, derniere: i === liste.length - 1 }))
</script>

<template>
  <section id="parcours" class="conteneur parcours" aria-labelledby="titre-parcours">
    <h2 id="titre-parcours">Cinq étapes, toujours visibles</h2>
    <ol>
      <li v-for="etape in etapes" :key="etape.titre" :class="{ premiere: etape.premiere }">
        <span class="repere" aria-hidden="true"><b /><i v-if="!etape.derniere" /></span>
        <div>
          <strong>{{ etape.titre }}</strong>
          <span>{{ etape.detail }}</span>
        </div>
      </li>
    </ol>
  </section>
</template>

<style scoped>
.parcours { padding-block: clamp(48px, 8vw, 80px); display: flex; flex-direction: column; gap: 36px; }
ol { list-style: none; margin: 0; padding: 0; display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); }
li { display: flex; flex-direction: column; gap: 12px; padding-right: 12px; }
.repere { display: flex; align-items: center; }
.repere b { flex: none; width: 28px; height: 28px; border-radius: 50%; border: 3px solid var(--trait); background: var(--fond); }
.repere i { flex: 1; height: 4px; background: var(--trait); }
.premiere .repere b { border-color: var(--or); background: radial-gradient(#2b1e00 0 4px, var(--or) 5px); }
strong { display: block; font-size: 17px; }
li span:not(.repere) { color: var(--texte-doux); font-size: 15px; }
@media (max-width: 760px) {
  ol { grid-template-columns: minmax(0, 1fr); }
  li { flex-direction: row; gap: 16px; padding: 0; }
  .repere { flex-direction: column; align-self: stretch; }
  .repere i { width: 4px; height: auto; min-height: 30px; }
  li div { padding-bottom: 20px; }
}
</style>
