<script setup lang="ts">
import { computed } from 'vue'

// Pastille de statut (maquette « Statuts ») : la couleur n'est jamais seule,
// chaque ton porte aussi une icône ou un libellé explicite.
export type TonStatut = 'neutre' | 'selection' | 'encours' | 'valide' | 'refus' | 'ia'

const props = defineProps<{ ton: TonStatut; libelle: string }>()

const ICONES: Record<TonStatut, string> = {
  neutre: '',
  selection: '',
  encours: 'pi pi-clock',
  valide: 'pi pi-check',
  refus: 'pi pi-times',
  ia: 'pi pi-sparkles',
}
const icone = computed(() => ICONES[props.ton])
const classe = computed(() => `ton-${props.ton}`)
</script>

<template>
  <span class="pastille" :class="classe">
    <i v-if="icone" :class="icone" aria-hidden="true" />
    {{ libelle }}
  </span>
</template>

<style scoped>
.pastille {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 10px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.4;
  white-space: nowrap;
}
.pastille i {
  font-size: 12px;
}
.ton-neutre {
  background: #e6eceb;
  color: #3d5459;
}
.ton-selection {
  background: #dcedec;
  color: #0a4a50;
}
.ton-encours {
  background: #fdf0cf;
  color: #744e00;
}
.ton-valide {
  background: #ddf0e3;
  color: #1e6b42;
}
.ton-refus {
  background: #f9e3dd;
  color: #8e2e1b;
}
.ton-ia {
  background: #fdf0cf;
  color: #744e00;
}
</style>
