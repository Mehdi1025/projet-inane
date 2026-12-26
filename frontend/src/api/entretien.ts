import { apiClient } from '@/api/client'
import type { Entretien } from '@/types'

export interface PlanifierEntretien {
  candidatureId: string
  debut: string
  dureeMinutes: number
  lieu?: string
  lienVisio?: string
  participantIds?: string[]
}

export async function calendrierEntretiens(du?: string, au?: string): Promise<Entretien[]> {
  const { data } = await apiClient.get<Entretien[]>('/entretiens/calendrier', { params: { du, au } })
  return data
}

export async function planifierEntretien(payload: PlanifierEntretien): Promise<Entretien> {
  const { data } = await apiClient.post<Entretien>('/entretiens', payload)
  return data
}

export async function annulerEntretien(id: string): Promise<Entretien> {
  const { data } = await apiClient.patch<Entretien>(`/entretiens/${id}/annuler`)
  return data
}