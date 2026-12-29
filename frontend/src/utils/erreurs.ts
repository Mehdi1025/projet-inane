import type { ApiError } from '@/types'
import axios from 'axios'

/** Message lisible à partir d'une erreur d'appel API (message du back, sinon texte par défaut). */
export function messageErreur(e: unknown, parDefaut: string): string {
  if (axios.isAxiosError(e) && e.response?.data) {
    const data = e.response.data as Partial<ApiError>
    if (typeof data.message === 'string' && data.message.length > 0) return data.message
  }
  return parDefaut
}
