import { apiClient } from '@/api/client'
import type { PointEvolution, TableauDeBord } from '@/types'

export async function obtenirTableauDeBord(): Promise<TableauDeBord> {
  const { data } = await apiClient.get<TableauDeBord>('/statistiques')
  return data
}

export async function obtenirEvolution(mois = 6): Promise<PointEvolution[]> {
  const { data } = await apiClient.get<PointEvolution[]>('/statistiques/evolution', { params: { mois } })
  return data
}