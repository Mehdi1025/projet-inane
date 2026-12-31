<script setup lang="ts">
import { computed } from 'vue'

// « Le parcours » (maquette) : un seul composant montre l'avancement partout.
// Une coche, un point et un cercle vide distinguent les états sans dépendre de la couleur.
export interface EtapeFrise {
  libelle: string
  detail?: string
  etat: 'fait' | 'encours' | 'avenir' | 'arret'
}

const props = defineProps<{ etapes: EtapeFrise[]; sombre?: boolean; compacte?: boolean }>()

const TEXTE_ETAT = { fait: 'terminée', encours: 'en cours', avenir: 'à venir', arret: 'arrêtée' } as const
const lignes = computed(() =>
  props.etapes.map((e, i) => ({
    ...e,
    cle: `${i}-${e.libelle}`,
    classe: `etape-${e.etat}`,
    // Le trait qui suit une étape est plein si l'étape suivante est atteinte.
    traitPlein: i < props.etapes.length - 1 && props.etapes[i + 1]!.etat !== 'avenir',
    derniere: i === props.etapes.length - 1,
    lecteur: `${e.libelle}, ${TEXTE_ETAT[e.etat]}${e.detail ? `, ${e.detail}` : ''}`,
  })),
)
</script>

<template>
  <ol class="frise" :class="{ sombre, compacte }">
    <li v-for="l in lignes" :key="l.cle" :class="[l.classe, { 'trait-plein': l.traitPlein, derniere: l.derniere }]" :aria-label="l.lecteur">
      <span class="repere" aria-hidden="true">
        <i v-if="l.etat === 'fait'" class="pi pi-check" />
        <i v-else-if="l.etat === 'arret'" class="pi pi-times" />
      </span>
      <span class="libelle" aria-hidden="true">{{ l.libelle }}</span>
      <span v-if="l.detail && !compacte" class="detail" aria-hidden="true">{{ l.detail }}</span>
    </li>
  </ol>
</template>

<style scoped>
.frise {
  --trait: #b9cbc9;
  --trait-plein: var(--p-petrole);
  --repere-fond: #fff;
  --texte-detail: var(--p-texte-doux);
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  grid-auto-columns: minmax(0, 1fr);
  grid-auto-flow: column;
}
.sombre {
  --trait: rgba(255, 255, 255, 0.3);
  --trait-plein: #fff;
  --repere-fond: transparent;
  --texte-detail: #b8d3d2;
  color: #fff;
}
li {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding-right: 12px;
  min-width: 0;
}
/* Trait vers l'étape suivante */
li:not(.derniere)::after {
  content: '';
  position: absolute;
  top: 12px;
  left: 26px;
  right: 2px;
  height: 3px;
  border-radius: 2px;
  background: var(--trait);
}
li.trait-plein::after {
  background: var(--trait-plein);
}
.repere {
  position: relative;
  z-index: 1;
  width: 26px;
  height: 26px;
  margin-bottom: 8px;
  border-radius: 50%;
  border: 3px solid var(--trait);
  background: var(--repere-fond);
  display: grid;
  place-items: center;
  font-size: 11px;
}
.etape-fait .repere {
  border-color: var(--p-petrole);
  background: var(--p-petrole);
  color: #fff;
}
.sombre .etape-fait .repere {
  border-color: #fff;
  background: #fff;
  color: var(--p-nuit);
}
.etape-encours .repere {
  border-color: var(--p-or);
  background: var(--p-or);
}
.etape-encours .repere::after {
  content: '';
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--p-or-texte);
}
.etape-arret .repere {
  border-color: var(--p-brique);
  background: var(--p-brique);
  color: #fff;
}
.libelle {
  font-weight: 600;
  overflow-wrap: anywhere;
}
.detail {
  font-size: 14px;
  color: var(--texte-detail);
}
.compacte .libelle {
  font-weight: 500;
  font-size: 15px;
}
.etape-avenir .libelle {
  font-weight: 500;
}
@media (max-width: 640px) {
  .frise:not(.compacte) {
    grid-auto-flow: row;
    gap: 14px;
  }
  .frise:not(.compacte) li {
    display: grid;
    grid-template-columns: 26px 1fr;
    column-gap: 12px;
    padding: 0;
  }
  .frise:not(.compacte) .repere {
    grid-row: span 2;
    margin: 0;
  }
  .frise:not(.compacte) li:not(.derniere)::after {
    top: 28px;
    bottom: -14px;
    left: 11.5px;
    right: auto;
    width: 3px;
    height: auto;
  }
  .compacte .libelle {
    font-size: 13px;
  }
}
</style>
