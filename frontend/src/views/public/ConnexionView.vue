<script setup lang="ts">
import { useAuthStore } from '@/stores/auth'
import type { ApiError } from '@/types'
import axios from 'axios'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Password from 'primevue/password'
import { computed, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const email = ref('')
const motDePasse = ref('')
const chargement = ref(false)
const erreur = ref<string | null>(null)
// Retour depuis la page « Nouveau mot de passe ».
const motDePasseChange = computed(() => route.query.reinitialise === '1')

async function soumettre() {
  erreur.value = null
  chargement.value = true
  try {
    const profil = await auth.connexion({
      email: email.value,
      motDePasse: motDePasse.value,
    })
    const redirect = route.query.redirect
    if (typeof redirect === 'string' && redirect.length > 0) {
      await router.push(redirect)
      return
    }
    await router.push(auth.espacePourRole(profil.role))
  } catch (e) {
    if (axios.isAxiosError(e) && e.response?.data) {
      const data = e.response.data as ApiError
      erreur.value = data.message ?? 'Connexion impossible.'
    } else {
      erreur.value = 'Connexion impossible.'
    }
  } finally {
    chargement.value = false
  }
}
</script>

<template>
  <section class="page auth-page">
    <h1>Connexion</h1>
    <form class="formulaire" @submit.prevent="soumettre">
      <Message v-if="motDePasseChange" severity="success" :closable="false">
        Votre mot de passe a été changé. Vous pouvez vous connecter.
      </Message>
      <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>
      <label>
        E-mail
        <InputText v-model="email" type="email" autocomplete="username" required />
      </label>
      <label>
        Mot de passe
        <Password
          v-model="motDePasse"
          toggle-mask
          :feedback="false"
          input-class="w-full"
          :input-props="{ autocomplete: 'current-password' }"
          required
        />
      </label>
      <RouterLink :to="{ name: 'mot-de-passe-oublie' }" class="oubli">Mot de passe oublié ?</RouterLink>
      <Button type="submit" label="Se connecter" :loading="chargement" />
    </form>
    <p>
      Pas encore de compte ?
      <RouterLink to="/inscription">S'inscrire</RouterLink>
    </p>
  </section>
</template>
<style scoped>
.oubli {
  align-self: flex-start;
  font-size: 0.9rem;
  text-decoration: underline;
}
</style>
