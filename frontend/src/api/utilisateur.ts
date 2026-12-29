import { apiClient } from '@/api/client'
import type { Role, Utilisateur } from '@/types'

export async function listerUtilisateurs(): Promise<Utilisateur[]> {
  const { data } = await apiClient.get<Utilisateur[]>('/utilisateurs')
  return data
}

export async function changerActivationUtilisateur(id: string, actif: boolean): Promise<Utilisateur> {
  const { data } = await apiClient.patch<Utilisateur>(`/utilisateurs/${id}/activation`, { actif })
  return data
}
/** Compte interne créé par la RH (les candidats s'inscrivent eux-mêmes). */
export interface NouvelUtilisateur {
  email: string
  motDePasse: string
  prenom: string
  nom: string
  telephone: string | null
  role: Exclude<Role, 'CANDIDAT'>
}

export async function creerUtilisateur(payload: NouvelUtilisateur): Promise<Utilisateur> {
  const { data } = await apiClient.post<Utilisateur>('/utilisateurs', payload)
  return data
}

export async function changerRoleUtilisateur(id: string, role: Exclude<Role, 'CANDIDAT'>): Promise<Utilisateur> {
  const { data } = await apiClient.patch<Utilisateur>(`/utilisateurs/${id}/role`, { role })
  return data
}
