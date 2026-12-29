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

/** Données d'une offre envoyées à la création ou à la modification (OffreRequest). */
export interface OffrePayload {
  titre: string
  description: string
  lieu: string
  typeContrat: TypeContrat
  salaireMin: number | null
  salaireMax: number | null
  competences: string[]
}

/** Crée une offre en brouillon. */
export async function creerOffre(payload: OffrePayload): Promise<Offre> {
  const { data } = await apiClient.post<Offre>('/offres', payload)
  return data
}

export async function modifierOffre(id: string, payload: OffrePayload): Promise<Offre> {
  const { data } = await apiClient.put<Offre>(`/offres/${id}`, payload)
  return data
}

/** Brouillon → publiée (visible des candidats). */
export async function publierOffre(id: string): Promise<Offre> {
  const { data } = await apiClient.patch<Offre>(`/offres/${id}/publier`)
  return data
}

/** Publiée → clôturée (plus de nouvelles candidatures). */
export async function cloturerOffre(id: string): Promise<Offre> {
  const { data } = await apiClient.patch<Offre>(`/offres/${id}/cloturer`)
  return data
}

/** Suppression définitive, possible seulement pour un brouillon. */
export async function supprimerOffre(id: string): Promise<void> {
  await apiClient.delete(`/offres/${id}`)
}
