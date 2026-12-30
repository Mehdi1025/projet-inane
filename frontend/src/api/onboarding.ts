import { apiClient } from '@/api/client'
import type { DocumentOnboarding, DossierOnboarding, EtapeOnboarding, ModeleEtapeOnboarding } from '@/types'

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
/** Dossier complet (RH, mentor du dossier ou employé). */
export async function obtenirDossierOnboarding(id: string): Promise<DossierOnboarding> {
  const { data } = await apiClient.get<DossierOnboarding>(`/onboardings/${id}`)
  return data
}

// --- Réservé à la RH ---

export async function assignerMentor(id: string, mentorId: string): Promise<DossierOnboarding> {
  const { data } = await apiClient.patch<DossierOnboarding>(`/onboardings/${id}/mentor`, { mentorId })
  return data
}

/** dateArrivee au format AAAA-MM-JJ. */
export async function definirDateArrivee(id: string, dateArrivee: string): Promise<DossierOnboarding> {
  const { data } = await apiClient.patch<DossierOnboarding>(`/onboardings/${id}/date-arrivee`, { dateArrivee })
  return data
}

/** Demande un document de plus à l'employé. */
export async function demanderDocument(id: string, libelle: string): Promise<DossierOnboarding> {
  const { data } = await apiClient.post<DossierOnboarding>(`/onboardings/${id}/documents`, { libelle })
  return data
}

export async function validerDocument(documentId: string): Promise<DocumentOnboarding> {
  const { data } = await apiClient.patch<DocumentOnboarding>(`/onboardings/documents/${documentId}/valider`)
  return data
}

/** Le commentaire est montré à l'employé pour qu'il dépose une nouvelle version. */
export async function refuserDocument(documentId: string, commentaire: string): Promise<DocumentOnboarding> {
  const { data } = await apiClient.patch<DocumentOnboarding>(`/onboardings/documents/${documentId}/refuser`, {
    commentaire,
  })
  return data
}

/** Possible seulement quand toutes les étapes sont faites et tous les documents validés. */
export async function terminerDossier(id: string): Promise<DossierOnboarding> {
  const { data } = await apiClient.patch<DossierOnboarding>(`/onboardings/${id}/terminer`)
  return data
}

/** PDF déposé par l'employé. Récupéré avec le jeton, puis ouvert depuis une URL locale. */
export async function fichierDocumentOnboarding(documentId: string): Promise<Blob> {
  const { data } = await apiClient.get<Blob>(`/onboardings/documents/${documentId}/fichier`, {
    responseType: 'blob',
  })
  return data
}

// --- Modèle d'étapes (RH) ---

export interface ModeleEtapePayload {
  ordre: number
  libelle: string
  description: string | null
}

export async function listerModeleEtapes(): Promise<ModeleEtapeOnboarding[]> {
  const { data } = await apiClient.get<ModeleEtapeOnboarding[]>('/onboardings/modele-etapes')
  return data
}

export async function ajouterModeleEtape(payload: ModeleEtapePayload): Promise<ModeleEtapeOnboarding> {
  const { data } = await apiClient.post<ModeleEtapeOnboarding>('/onboardings/modele-etapes', payload)
  return data
}

export async function modifierModeleEtape(id: string, payload: ModeleEtapePayload): Promise<ModeleEtapeOnboarding> {
  const { data } = await apiClient.put<ModeleEtapeOnboarding>(`/onboardings/modele-etapes/${id}`, payload)
  return data
}

export async function supprimerModeleEtape(id: string): Promise<void> {
  await apiClient.delete(`/onboardings/modele-etapes/${id}`)
}
