import { apiClient } from '@/api/client'
import type { Candidature, StatutCandidature } from '@/types'

export interface DepotCandidature {
  offreId: string
  cv: File
  lettreTexte?: string
  lettre?: File
  consentementRgpd: boolean
}

/** Dépôt de candidature (multipart, candidat connecté). */
export async function deposerCandidature(depot: DepotCandidature): Promise<Candidature> {
  const form = new FormData()
  form.append('offreId', depot.offreId)
  form.append('cv', depot.cv)
  if (depot.lettreTexte) {
    form.append('lettreTexte', depot.lettreTexte)
  }
  if (depot.lettre) {
    form.append('lettre', depot.lettre)
  }
  form.append('consentementRgpd', String(depot.consentementRgpd))
  const { data } = await apiClient.post<Candidature>('/candidatures', form)
  return data
}

export async function mesCandidatures(): Promise<Candidature[]> {
  const { data } = await apiClient.get<Candidature[]>('/candidatures/moi')
  return data
}

export async function retirerCandidature(id: string): Promise<Candidature> {
  const { data } = await apiClient.patch<Candidature>(`/candidatures/${id}/retirer`)
  return data
}

export async function candidaturesParOffre(offreId: string): Promise<Candidature[]> {
  const { data } = await apiClient.get<Candidature[]>(`/candidatures/offre/${offreId}`)
  return data
}

export async function changerStatutCandidature(
  id: string,
  statut: StatutCandidature,
): Promise<Candidature> {
  const { data } = await apiClient.patch<Candidature>(`/candidatures/${id}/statut`, { statut })
  return data
}