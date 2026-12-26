import { apiClient } from '@/api/client'
import type { CopieCandidat, CopieCorrigee, PassageTest } from '@/types'

export interface EnvoiTest {
  testId: string
  candidatureId: string
  dateLimite: string
}

export interface ReponseSoumission {
  questionId: string
  choixIds?: string[]
  texte?: string
}

export async function envoyerTest(envoi: EnvoiTest): Promise<PassageTest> {
  const { data } = await apiClient.post<PassageTest>('/passages', envoi)
  return data
}

export async function passagesParCandidature(candidatureId: string): Promise<PassageTest[]> {
  const { data } = await apiClient.get<PassageTest[]>(`/passages/candidature/${candidatureId}`)
  return data
}

export async function mesTests(): Promise<PassageTest[]> {
  const { data } = await apiClient.get<PassageTest[]>('/passages/moi')
  return data
}

export async function demarrerTest(passageId: string): Promise<CopieCandidat> {
  const { data } = await apiClient.post<CopieCandidat>(`/passages/${passageId}/demarrer`)
  return data
}

export async function soumettreTest(passageId: string, reponses: ReponseSoumission[]): Promise<PassageTest> {
  const { data } = await apiClient.post<PassageTest>(`/passages/${passageId}/soumettre`, { reponses })
  return data
}

export async function obtenirCopiePassage(passageId: string): Promise<CopieCorrigee> {
  const { data } = await apiClient.get<CopieCorrigee>(`/passages/${passageId}/copie`)
  return data
}

export interface NoteQuestionOuverte {
  questionId: string
  points: number
}

export async function corrigerPassage(passageId: string, notes: NoteQuestionOuverte[]): Promise<CopieCorrigee> {
  const { data } = await apiClient.patch<CopieCorrigee>(`/passages/${passageId}/correction`, { notes })
  return data
}