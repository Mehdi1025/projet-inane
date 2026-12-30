import { apiClient } from '@/api/client'
import type { NotificationApp, Page } from '@/types'

/** Notifications de l'utilisateur connecté, les plus récentes d'abord. */
export async function listerNotifications(size = 10): Promise<Page<NotificationApp>> {
  const { data } = await apiClient.get<Page<NotificationApp>>('/notifications', {
    params: { size, sort: 'createdAt,desc' },
  })
  return data
}

export async function compterNonLues(): Promise<number> {
  const { data } = await apiClient.get<{ nombre: number }>('/notifications/non-lues/nombre')
  return data.nombre
}

export async function marquerLue(id: string): Promise<NotificationApp> {
  const { data } = await apiClient.patch<NotificationApp>(`/notifications/${id}/lue`)
  return data
}

export async function toutMarquerLu(): Promise<void> {
  await apiClient.patch('/notifications/tout-lire')
}
