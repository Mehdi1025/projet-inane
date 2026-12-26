import { apiClient } from '@/api/client'
import type { Offre, Page, TypeContrat } from '@/types'

export interface RechercheOffres {
  lieu?: string
  typeContrat?: TypeContrat
  motCle?: string
  page?: number
  size?: number
}

/** Offres publiées, visibles sans connexion, les plus récentes d'abord (EF-03). */
export async function rechercherOffresPubliques(params: RechercheOffres = {}): Promise<Page<Offre>> {
  const { data } = await apiClient.get<Page<Offre>>('/offres/publiques', { params })
  return data
}

/** Fiche d'une offre publiée (EF-04). */
export async function obtenirOffrePublique(id: string): Promise<Offre> {
  const { data } = await apiClient.get<Offre>(`/offres/publiques/${id}`)
  return data
}

/** Offres du back-office (RH / recruteur). */
export async function listerMesOffres(): Promise<Offre[]> {
  const { data } = await apiClient.get<Offre[]>('/offres')
  return data
}
