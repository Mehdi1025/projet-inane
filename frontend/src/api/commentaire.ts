import type { CommentaireCandidature } from '@/types'
import { apiClient } from '@/api/client'

/** Notes internes d'une candidature, de la plus ancienne à la plus récente (RH, recruteur). */
export async function listerCommentaires(candidatureId: string): Promise<CommentaireCandidature[]> {
  const { data } = await apiClient.get<CommentaireCandidature[]>(`/candidatures/${candidatureId}/commentaires`)
  return data
}

/** Ajoute une note interne (5000 caractères au plus). */
export async function ajouterCommentaire(candidatureId: string, contenu: string): Promise<CommentaireCandidature> {
  const { data } = await apiClient.post<CommentaireCandidature>(`/candidatures/${candidatureId}/commentaires`, {
    contenu,
  })
  return data
}
