<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ source: string }>()

/** Découpe simple en sections ## titre (AM9). */
const sections = computed(() => {
  const blocs = props.source.split(/^## /m).filter(Boolean)
  if (blocs.length === 0) {
    return [{ titre: null as string | null, corps: props.source }]
  }
  return blocs.map((bloc) => {
    const ligne = bloc.indexOf('\n')
    if (ligne < 0) return { titre: bloc.trim(), corps: '' }
    return { titre: bloc.slice(0, ligne).trim(), corps: bloc.slice(ligne + 1).trim() }
  })
})
</script>

<template>
  <article class="contenu-md conteneur">
    <section v-for="(sec, i) in sections" :key="i" class="bloc">
      <h2 v-if="sec.titre">{{ sec.titre }}</h2>
      <p v-for="(para, j) in sec.corps.split(/\n\n+/)" :key="j">{{ para }}</p>
    </section>
  </article>
</template>

<style scoped>
.contenu-md {
  padding-block: clamp(24px, 4vw, 48px);
  display: flex;
  flex-direction: column;
  gap: 24px;
}
.bloc p {
  margin: 0 0 12px;
  color: var(--texte-doux);
  line-height: 1.6;
}
.bloc h2 {
  font-size: 1.25rem;
  margin-bottom: 8px;
}
</style>