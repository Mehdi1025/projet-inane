import { connecter, inscrire, type ConnexionPayload, type InscriptionPayload } from '@/api/auth'
import type { Role, Utilisateur } from '@/types'
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

function lireUtilisateur(): Utilisateur | null {
  const brut = localStorage.getItem('utilisateur')
  if (!brut) return null
  try {
    return JSON.parse(brut) as Utilisateur
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(localStorage.getItem('token'))
  const utilisateur = ref<Utilisateur | null>(lireUtilisateur())

  const estConnecte = computed(() => Boolean(token.value))

  const estRH = computed(() => utilisateur.value?.role === 'RH')
  const estRecruteur = computed(() => utilisateur.value?.role === 'RECRUTEUR')
  const estCandidat = computed(() => utilisateur.value?.role === 'CANDIDAT')

  function appliquerSession(nouveauToken: string, profil: Utilisateur) {
    token.value = nouveauToken
    utilisateur.value = profil
    localStorage.setItem('token', nouveauToken)
    localStorage.setItem('utilisateur', JSON.stringify(profil))
  }

  function deconnecter() {
    token.value = null
    utilisateur.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('utilisateur')
  }

  async function connexion(payload: ConnexionPayload) {
    const reponse = await connecter(payload)
    appliquerSession(reponse.token, reponse.utilisateur)
    return reponse.utilisateur
  }

  async function inscription(payload: InscriptionPayload) {
    const reponse = await inscrire(payload)
    appliquerSession(reponse.token, reponse.utilisateur)
    return reponse.utilisateur
  }

  function espacePourRole(role: Role): string {
    switch (role) {
      case 'RH':
        return '/rh/tableau-de-bord'
      case 'RECRUTEUR':
        return '/recruteur/candidatures'
      case 'CANDIDAT':
        return '/candidat/mes-candidatures'
    }
  }

  return {
    token,
    utilisateur,
    estConnecte,
    estRH,
    estRecruteur,
    estCandidat,
    connexion,
    inscription,
    deconnecter,
    espacePourRole,
  }
})