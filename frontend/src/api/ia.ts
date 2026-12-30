import { apiClient } from '@/api/client'
import {
  ASSISTANT_SIMULE,
  RECOMMANDATIONS_SIMULEES,
} from '@/api/iaSimulee'
import type { AnalyseCv, AssistantProfil, Candidature, RecommandationOffre } from '@/types'

// --- Côté recruteur / RH : API existantes (M7, M8) ---

/** Recalcule le score de correspondance d'une candidature (M8, synchrone). */
export async function recalculerScore(candidatureId: string): Promise<Candidature> {
  const { data } = await apiClient.post<Candidature>(`/candidatures/${candidatureId}/score/recalculer`)
  return data
}

/** Analyse structurée du CV (M7). Répond 404 tant que l'analyse n'existe pas. */
export async function obtenirAnalyseCv(candidatureId: string): Promise<AnalyseCv> {
  const { data } = await apiClient.get<AnalyseCv>(`/candidatures/${candidatureId}/analyse-cv`)
  return data
}

export async function relancerAnalyseCv(candidatureId: string): Promise<AnalyseCv> {
  const { data } = await apiClient.post<AnalyseCv>(`/candidatures/${candidatureId}/analyse-cv/relancer`)
  return data
}

// --- Côté candidat : M9 et M10, pas encore livrés par le back ---
// Contrat proposé à Mahdi. Tant que VITE_IA_SIMULEE n'est pas « false »,
// les écrans affichent des données d'exemple, signalées comme telles.

export const IA_SIMULEE = import.meta.env.VITE_IA_SIMULEE !== 'false'

/** M9 — GET /api/ia/recommandations?limite=5 (rôle CANDIDAT). */
export async function obtenirRecommandations(limite = 5): Promise<RecommandationOffre[]> {
  if (IA_SIMULEE) return RECOMMANDATIONS_SIMULEES.slice(0, limite)
  const { data } = await apiClient.get<RecommandationOffre[]>('/ia/recommandations', { params: { limite } })
  return data
}

/** M10 — POST /api/ia/assistant { offreId } (rôle CANDIDAT). */
export async function demanderConseils(offreId: string): Promise<AssistantProfil> {
  if (IA_SIMULEE) {
    const offre = RECOMMANDATIONS_SIMULEES.find((r) => r.offre.id === offreId)?.offre
    return { ...ASSISTANT_SIMULE, offreId, offreTitre: offre?.titre ?? ASSISTANT_SIMULE.offreTitre }
  }
  const { data } = await apiClient.post<AssistantProfil>('/ia/assistant', { offreId })
  return data
}
