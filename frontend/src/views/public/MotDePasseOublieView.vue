<script setup lang="ts">
import { demanderReinitialisation } from '@/api/auth'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import { ref } from 'vue'
import { RouterLink } from 'vue-router'

const email = ref('')
const chargement = ref(false)
const envoye = ref(false)
const erreur = ref<string | null>(null)

async function soumettre() {
  erreur.value = null
  chargement.value = true
  try {
    await demanderReinitialisation(email.value.trim())
    envoye.value = true
  } catch {
    erreur.value = 'La demande n’a pas pu être envoyée. Vérifiez votre connexion et réessayez.'
  } finally {
    chargement.value = false
  }
}

function recommencer() {
  envoye.value = false
}
</script>

<template>
  <section class="page auth-page">
    <h1>Mot de passe oublié</h1>

    <!-- Le message est le même que le compte existe ou non : on ne révèle pas qui est inscrit. -->
    <div v-if="envoye" class="formulaire">
      <Message severity="success" :closable="false">
        Si un compte existe pour {{ email }}, un lien de réinitialisation vient d’y être envoyé. Il est valable 1 heure.
      </Message>
      <p class="aide">Pensez à regarder dans les courriers indésirables.</p>
      <div class="actions">
        <RouterLink :to="{ name: 'connexion' }">Retour à la connexion</RouterLink>
        <button type="button" class="lien" @click="recommencer">Utiliser une autre adresse</button>
      </div>
    </div>

    <form v-else class="formulaire" @submit.prevent="soumettre">
      <p class="aide">Indiquez l’adresse de votre compte. Nous vous enverrons un lien pour choisir un nouveau mot de passe.</p>
      <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>
      <label>
        E-mail
        <InputText v-model="email" type="email" autocomplete="username" required />
      </label>
      <Button type="submit" label="Envoyer le lien" :loading="chargement" />
      <RouterLink :to="{ name: 'connexion' }">Retour à la connexion</RouterLink>
    </form>
  </section>
</template>

<style scoped>
.aide {
  margin: 0;
  color: #4a6166;
}
.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
  align-items: center;
}
.lien {
  text-decoration: underline;
  min-height: 44px;
}
</style>
