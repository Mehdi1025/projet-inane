import { apiClient } from '@/api/client'
import type { TestEvaluation } from '@/types'

export interface CreerTest {
  titre: string
  description?: string
  dureeMinutes: number
  questionIds: string[]
}

export async function listerTests(): Promise<TestEvaluation[]> {
  const { data } = await apiClient.get<TestEvaluation[]>('/tests')
  return data
}

export async function creerTest(payload: CreerTest): Promise<TestEvaluation> {
  const { data } = await apiClient.post<TestEvaluation>('/tests', payload)
  return data
}