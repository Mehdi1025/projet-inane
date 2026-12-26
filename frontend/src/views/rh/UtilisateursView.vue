<script setup lang="ts">
import { changerActivationUtilisateur, listerUtilisateurs } from '@/api/utilisateur'
import type { Utilisateur } from '@/types'
import Message from 'primevue/message'
import { onMounted, ref } from 'vue'

const utilisateurs = ref<Utilisateur[]>([])
const etat = ref<'chargement' | 'pret' | 'erreur'>('chargement')
const erreur = ref<string | null>(null)
const actionId = ref<string | null>(null)

async function charger() {
  etat.value = 'chargement'
  erreur.value = null
  try {
    utilisateurs.value = await listerUtilisateurs()
    etat.value = 'pret'
  } catch {
    etat.value = 'erreur'
  }
}

onMounted(() => void charger())

async function basculerActif(u: Utilisateur) {
  actionId.value = u.id
  erreur.value = null
  try {
    const maj = await changerActivationUtilisateur(u.id, !u.actif)
    utilisateurs.value = utilisateurs.value.map((x) => (x.id === maj.id ? maj : x))
  } catch {
    erreur.value = 'Modification impossible.'
  } finally {
    actionId.value = null
  }
}
</script>

<template>
  <section class="page">
    <h1>Utilisateurs</h1>

    <Message v-if="erreur" severity="error" :closable="false">{{ erreur }}</Message>

    <p v-if="etat === 'chargement'">Chargement…</p>
    <p v-else-if="etat === 'erreur'">Accès réservé RH ou backend indisponible.</p>

    <table v-else>
      <thead>
        <tr>
          <th>Nom</th>
          <th>E-mail</th>
          <th>Rôle</th>
          <th>Actif</th>
          <th></th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="u in utilisateurs" :key="u.id">
          <td>{{ u.prenom }} {{ u.nom }}</td>
          <td>{{ u.email }}</td>
          <td>{{ u.role }}</td>
          <td>{{ u.actif ? 'Oui' : 'Non' }}</td>
          <td>
            <button type="button" class="lien" :disabled="actionId === u.id" @click="basculerActif(u)">
              {{ u.actif ? 'Désactiver' : 'Activer' }}
            </button>
          </td>
        </tr>
      </tbody>
    </table>
  </section>
</template>

<style scoped>
table {
  width: 100%;
  border-collapse: collapse;
  background: #fff;
}
th,
td {
  border: 1px solid #e2e8f0;
  padding: 10px;
  text-align: left;
}
</style>