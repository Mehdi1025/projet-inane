import { apiClient } from '@/api/client'
import type { AuthResponse } from '@/types'

export interface InscriptionPayload {
  email: string
  motDePasse: string
  prenom: string
  nom: string
  telephone?: string
}

export interface ConnexionPayload {
  email: string
  motDePasse: string
}

export async function inscrire(payload: InscriptionPayload): Promise<AuthResponse> {
  const { data } = await apiClient.post<AuthResponse>('/auth/inscription', payload)
  return data
}

export async function connecter(payload: ConnexionPayload): Promise<AuthResponse> {
  const { data } = await apiClient.post<AuthResponse>('/auth/connexion', payload)
  return data
}

export async function chargerProfil() {
  const { data } = await apiClient.get<AuthResponse['utilisateur']>('/auth/moi')
  return data
}
/** Envoie un lien de réinitialisation si un compte existe (réponse identique sinon). */
export async function demanderReinitialisation(email: string): Promise<void> {
  await apiClient.post('/auth/mot-de-passe-oublie', { email })
}

/** Change le mot de passe avec le jeton reçu par e-mail (valable 1 h, usage unique). */
export async function reinitialiserMotDePasse(jeton: string, nouveauMotDePasse: string): Promise<void> {
  await apiClient.post('/auth/reinitialiser-mot-de-passe', { jeton, nouveauMotDePasse })
}
