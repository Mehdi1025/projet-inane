<script setup lang="ts">
import { useAuthStore } from '@/stores/auth'
import type { ApiError } from '@/types'
import axios from 'axios'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Password from 'primevue/password'
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'

const auth = useAuthStore()
const router = useRouter()

const email = ref('')
const motDePasse = ref('')
const prenom = ref('')
const nom = ref('')
const telephone = ref('')
const chargement = ref(false)
const erreur = ref<string | null>(null)

async function soumettre() {
  erreur.value = null
  chargement.value = true
  try {
    const profil = await auth.inscription({
      email: email.value,
      motDePasse: motDePasse.value,
      prenom: prenom.value,
      nom: nom.value,
      telephone: telephone.value || undefined,
    })
    await router.push(auth.espacePourRole(profil.role))
  } catch (e) {
    if (axios.isAxiosError(e) && e.response?.data) {
      const data = e.response.data as ApiError
      erreur.value = data.message ?? 'Inscription impossible.'
    } else {
      erreur.value = 'Inscription impossible.'
    }
  } finally {
    chargement.value = false
  }
}
</script>

<template>
  <section class="page auth-page">
    <h1>Inscription candidat</h1>
    <form class="formulaire" @submit.prevent="soumettre">
      <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>
      <label>
        Prénom
        <InputText v-model="prenom" required autocomplete="given-name" />
      </label>
      <label>
        Nom
        <InputText v-model="nom" required autocomplete="family-name" />
      </label>
      <label>
        E-mail
        <InputText v-model="email" type="email" required autocomplete="email" />
      </label>
      <label>
        Téléphone (optionnel)
        <InputText v-model="telephone" type="tel" autocomplete="tel" />
      </label>
      <label>
        Mot de passe (8 caractères minimum)
        <Password
          v-model="motDePasse"
          toggle-mask
          :feedback="false"
          input-class="w-full"
          :input-props="{ autocomplete: 'new-password' }"
          required
        />
      </label>
      <Button type="submit" label="Créer mon compte" :loading="chargement" />
    </form>
    <p>
      Déjà inscrit ?
      <RouterLink to="/connexion">Se connecter</RouterLink>
    </p>
  </section>
</template>