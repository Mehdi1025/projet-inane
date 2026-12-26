import { apiClient } from '@/api/client'
import type { DocumentOnboarding, DossierOnboarding, EtapeOnboarding } from '@/types'

export async function listerDossiersOnboarding(): Promise<DossierOnboarding[]> {
  const { data } = await apiClient.get<DossierOnboarding[]>('/onboardings')
  return data
}

export async function mesDossiersOnboarding(): Promise<DossierOnboarding[]> {
  const { data } = await apiClient.get<DossierOnboarding[]>('/onboardings/moi')
  return data
}

export async function changerEtapeOnboarding(etapeId: string, terminee: boolean): Promise<EtapeOnboarding> {
  const { data } = await apiClient.patch<EtapeOnboarding>(`/onboardings/etapes/${etapeId}`, { terminee })
  return data
}

export async function deposerDocumentOnboarding(documentId: string, fichier: File): Promise<DocumentOnboarding> {
  const form = new FormData()
  form.append('fichier', fichier)
  const { data } = await apiClient.post<DocumentOnboarding>(`/onboardings/documents/${documentId}/fichier`, form)
  return data
}