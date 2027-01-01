<script setup lang="ts">
import AuthCadre from '@/components/layout/AuthCadre.vue'
import { reinitialiserMotDePasse } from '@/api/auth'
import axios from 'axios'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Password from 'primevue/password'
import { computed, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'

const LONGUEUR_MIN = 8

const route = useRoute()
const router = useRouter()

// Le lien reçu par e-mail a la forme /reinitialiser-mot-de-passe?jeton=…
const jeton = computed(() => (typeof route.query.jeton === 'string' ? route.query.jeton : ''))
const sansJeton = computed(() => jeton.value.length === 0)

const motDePasse = ref('')
const confirmation = ref('')
const tente = ref(false)
const chargement = ref(false)
const erreur = ref<string | null>(null)
const jetonInvalide = ref(false)

const tropCourt = computed(() => motDePasse.value.length < LONGUEUR_MIN)
const different = computed(() => confirmation.value !== motDePasse.value)
const erreurMotDePasse = computed(() =>
  tente.value && tropCourt.value ? `Le mot de passe doit faire au moins ${LONGUEUR_MIN} caractères.` : '',
)
const erreurConfirmation = computed(() =>
  tente.value && !tropCourt.value && different.value ? 'Les deux mots de passe ne sont pas identiques.' : '',
)

async function soumettre() {
  tente.value = true
  erreur.value = null
  if (tropCourt.value || different.value) return
  chargement.value = true
  try {
    await reinitialiserMotDePasse(jeton.value, motDePasse.value)
    await router.push({ name: 'connexion', query: { reinitialise: '1' } })
  } catch (e) {
    if (axios.isAxiosError(e) && e.response?.status === 404) {
      jetonInvalide.value = true
    } else {
      erreur.value = 'Le mot de passe n’a pas pu être changé. Réessayez dans un instant.'
    }
  } finally {
    chargement.value = false
  }
}
</script>

<template>
  <AuthCadre titre="Nouveau mot de passe" sous-titre="Choisissez le mot de passe que vous utiliserez pour vous connecter.">
    <div v-if="sansJeton || jetonInvalide" class="formulaire">
      <Message severity="warn" :closable="false">
        Ce lien n’est plus valable. Il a expiré (1 heure), a déjà servi ou est incomplet.
      </Message>
      <RouterLink :to="{ name: 'mot-de-passe-oublie' }" class="bouton">Demander un nouveau lien</RouterLink>
    </div>

    <form v-else class="formulaire" novalidate @submit.prevent="soumettre">
      <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>
      <div class="champ-auth">
        <label for="reinit-mdp">Nouveau mot de passe</label>
        <Password
          v-model="motDePasse"
          input-id="reinit-mdp"
          toggle-mask
          :feedback="false"
          input-class="w-full"
          :invalid="Boolean(erreurMotDePasse)"
          :input-props="{ autocomplete: 'new-password', 'aria-describedby': 'aide-mdp' }"
        />
        <span id="aide-mdp" :class="erreurMotDePasse ? 'erreur-champ' : 'aide-champ'">
          {{ erreurMotDePasse || `${LONGUEUR_MIN} caractères minimum.` }}
        </span>
      </div>
      <div class="champ-auth">
        <label for="reinit-confirmation">Confirmer le mot de passe</label>
        <Password
          v-model="confirmation"
          input-id="reinit-confirmation"
          toggle-mask
          :feedback="false"
          input-class="w-full"
          :invalid="Boolean(erreurConfirmation)"
          :input-props="{ autocomplete: 'new-password', 'aria-describedby': 'aide-confirmation' }"
        />
        <span id="aide-confirmation" class="erreur-champ" role="alert">{{ erreurConfirmation }}</span>
      </div>
      <Button type="submit" label="Enregistrer le mot de passe" :loading="chargement" />
    </form>
  </AuthCadre>
</template>
