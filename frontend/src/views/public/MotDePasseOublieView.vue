<script setup lang="ts">
import AuthCadre from '@/components/layout/AuthCadre.vue'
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
  <AuthCadre titre="Mot de passe oublié" sous-titre="Indiquez l’adresse de votre compte. Nous vous enverrons un lien pour choisir un nouveau mot de passe.">
    <!-- Le message est le même que le compte existe ou non : on ne révèle pas qui est inscrit. -->
    <div v-if="envoye" class="formulaire">
      <Message severity="success" :closable="false">
        Si un compte existe pour {{ email }}, un lien de réinitialisation vient d’y être envoyé. Il est valable 1 heure.
      </Message>
      <p class="aide-champ">Pensez à regarder dans les courriers indésirables.</p>
      <div class="actions">
        <RouterLink :to="{ name: 'connexion' }" class="bouton">Retour à la connexion</RouterLink>
        <button type="button" class="lien" @click="recommencer">Utiliser une autre adresse</button>
      </div>
    </div>

    <form v-else class="formulaire" @submit.prevent="soumettre">
      <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>
      <div class="champ-auth">
        <label for="oubli-email">Adresse e-mail</label>
        <InputText id="oubli-email" v-model="email" type="email" autocomplete="username" placeholder="prenom.nom@exemple.fr" required />
      </div>
      <Button type="submit" label="Envoyer le lien" :loading="chargement" />
      <RouterLink :to="{ name: 'connexion' }" class="lien-souligne retour"><i class="pi pi-arrow-left" aria-hidden="true" /> Retour à la connexion</RouterLink>
    </form>
  </AuthCadre>
</template>

<style scoped>
.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 20px;
  align-items: center;
}
.lien {
  min-height: 44px;
}
.retour {
  align-self: flex-start;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 44px;
}
.retour i {
  font-size: 13px;
}
</style>
