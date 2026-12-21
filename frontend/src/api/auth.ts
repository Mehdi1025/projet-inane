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