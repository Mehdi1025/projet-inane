<script setup lang="ts">
import { computed } from 'vue'

// Portrait illustré, réutilisable dans tous les écrans (listes, fiches, entretiens).
const props = withDefaults(
  defineProps<{ initiales: string; palette?: number; taille?: number; cheveuxLongs?: boolean }>(),
  { palette: 0, taille: 32, cheveuxLongs: false },
)

const PEAUX = ['#F0C9A8', '#D9A27A', '#A96F48', '#7A4A2E', '#F5D7BE']
const CHEVEUX = ['#2B1B14', '#5A3520', '#1B1B22', '#A8662F', '#3A2A4A']
const FONDS = ['#CFE3E2', '#FBE3A6', '#D7E2F2', '#F3D3C8', '#D3E8DA', '#E2DBF1']
const HAUTS = ['#0B5C63', '#744E00', '#3D5A8C', '#A93A24', '#1E6B42', '#5B4A8C']

// Les initiales choisissent toujours la même peau et les mêmes cheveux.
const graine = computed(() => props.initiales.charCodeAt(0) * 7 + (props.initiales.charCodeAt(1) || 0) * 3)
const peau = computed(() => PEAUX[graine.value % PEAUX.length])
const cheveux = computed(() => CHEVEUX[(graine.value >> 1) % CHEVEUX.length])
const style = computed(() => ({ background: FONDS[props.palette % FONDS.length] }))
const haut = computed(() => HAUTS[props.palette % HAUTS.length])
</script>

<template>
  <svg class="avatar" aria-hidden="true" :width="taille" :height="taille" viewBox="0 0 48 48" :style="style">
    <path v-if="cheveuxLongs" d="M12 40V20a12 12 0 0 1 24 0v20z" :fill="cheveux" />
    <path d="M6 50c0-11 8-15 18-15s18 4 18 15z" :fill="haut" />
    <path d="M20 28h8v8a4 4 0 0 1-8 0z" :fill="peau" />
    <circle cx="24" cy="21" r="8.6" :fill="peau" />
    <path v-if="cheveuxLongs" d="M14.5 22C14 10 34 9 33.6 22 30 20 27 17 25.5 14.5 23 18 18 20.5 14.5 22z" :fill="cheveux" />
    <path v-else d="M14.8 20C13 9 35 8 33.3 20c-1-3-2.5-5-4.3-5.5-4 1.2-8 .8-10.5 0-2 1-3 3-3.7 5.5z" :fill="cheveux" />
  </svg>
</template>

<style scoped>
.avatar { flex: none; display: block; border-radius: 50%; }
</style>
