import { apiClient } from '@/api/client'
import type { QuestionBanque, TypeQuestion } from '@/types'

export async function listerQuestions(type?: TypeQuestion): Promise<QuestionBanque[]> {
  const { data } = await apiClient.get<QuestionBanque[]>('/questions', { params: type ? { type } : {} })
  return data
}