import { apiClient } from '@/api/client'
import type { Utilisateur } from '@/types'

export async function listerUtilisateurs(): Promise<Utilisateur[]> {
  const { data } = await apiClient.get<Utilisateur[]>('/utilisateurs')
  return data
}

export async function changerActivationUtilisateur(id: string, actif: boolean): Promise<Utilisateur> {
  const { data } = await apiClient.patch<Utilisateur>(`/utilisateurs/${id}/activation`, { actif })
  return data
}