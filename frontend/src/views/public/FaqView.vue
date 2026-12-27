
<script setup lang="ts">
import { RouterLink } from 'vue-router'
import texte from '@/content/am9-faq.md?raw'

const questions = texte
  .replace(/\r\n?/g, '\n')
  .split(/^## /m)
  .filter(bloc => bloc.trim())
  .map(bloc => {
    const [titre, ...lignes] = bloc.trim().split('\n')

    return {
      titre,
      reponses: lignes.join('\n').trim().split(/\n\n+/),
    }
  })
</script>

<template>
  <section class="conteneur page-faq">
    <h1>Questions fréquentes</h1>

    <p class="introduction">
      Retrouvez les réponses aux questions les plus
      fréquentes concernant votre candidature et
      votre parcours sur Passerelle.
    </p>

    <div class="questions">
      <details
        v-for="question in questions"
        :key="question.titre"
        class="question"
      >
        <summary>{{ question.titre }}</summary>

        <div class="reponse">
          <p
            v-for="(paragraphe, index) in question.reponses"
            :key="index"
          >
            {{ paragraphe }}
          </p>
        </div>
      </details>
    </div>

    <p class="confidentialite">
      Pour en savoir plus sur vos données personnelles,
      consultez notre
      <RouterLink to="/rgpd">
        politique de confidentialité.
      </RouterLink>
    </p>
  </section>
</template>

<style scoped>
.page-faq {
  max-width: 900px;
  padding-block: clamp(32px, 5vw, 56px);
}

h1 {
  font-size: clamp(28px, 4vw, 38px);
  margin-bottom: 16px;
}

.introduction {
  color: var(--texte-doux);
  line-height: 1.7;
  margin-bottom: 36px;
}

.questions {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.question {
  border: 1px solid var(--trait);
  border-radius: var(--rayon);
  background: var(--surface);
  overflow: hidden;
}

.question summary {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  padding: 20px;
  font-weight: 600;
  color: var(--texte);
  cursor: pointer;
  list-style: none;
}

.question summary::-webkit-details-marker {
  display: none;
}

.question summary::after {
  content: '+';
  font-size: 24px;
  color: var(--lien);
}

.question[open] summary {
  background: var(--brume);
}

.question[open] summary::after {
  content: '−';
}

.reponse {
  padding: 4px 20px 20px;
  color: var(--texte-doux);
  line-height: 1.7;
}

.reponse p {
  margin: 14px 0 0;
}

.confidentialite {
  margin-top: 32px;
  color: var(--texte-doux);
  line-height: 1.7;
}
</style>
