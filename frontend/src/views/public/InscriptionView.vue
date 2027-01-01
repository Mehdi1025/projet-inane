<script setup lang="ts">
import AuthCadre from '@/components/layout/AuthCadre.vue'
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
  <AuthCadre titre="Créer un compte candidat" sous-titre="Postulez en quelques minutes et suivez chaque étape de vos candidatures.">
    <form class="formulaire" @submit.prevent="soumettre">
      <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>
      <div class="deux-colonnes">
        <div class="champ-auth">
          <label for="ins-prenom">Prénom</label>
          <InputText id="ins-prenom" v-model="prenom" required autocomplete="given-name" />
        </div>
        <div class="champ-auth">
          <label for="ins-nom">Nom</label>
          <InputText id="ins-nom" v-model="nom" required autocomplete="family-name" />
        </div>
      </div>
      <div class="champ-auth">
        <label for="ins-email">Adresse e-mail</label>
        <InputText id="ins-email" v-model="email" type="email" required autocomplete="email" placeholder="prenom.nom@exemple.fr" />
      </div>
      <div class="champ-auth">
        <label for="ins-tel">Téléphone (facultatif)</label>
        <InputText id="ins-tel" v-model="telephone" type="tel" autocomplete="tel" />
      </div>
      <div class="champ-auth">
        <label for="ins-mdp">Mot de passe</label>
        <Password
          v-model="motDePasse"
          input-id="ins-mdp"
          toggle-mask
          :feedback="false"
          input-class="w-full"
          :input-props="{ autocomplete: 'new-password', 'aria-describedby': 'ins-mdp-aide' }"
          required
        />
        <span id="ins-mdp-aide" class="aide-champ">8 caractères minimum.</span>
      </div>
      <Button type="submit" label="Créer mon compte" :loading="chargement" />
    </form>
    <p class="pied-auth">
      Déjà inscrit ?
      <RouterLink to="/connexion" class="lien-souligne">Se connecter</RouterLink>
    </p>
  </AuthCadre>
</template>

<style scoped>
.deux-colonnes {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 20px 16px;
}
</style>
