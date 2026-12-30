import { apiClient } from '@/api/client'
import type { PointEvolution, TableauDeBord } from '@/types'

export async function obtenirTableauDeBord(): Promise<TableauDeBord> {
  const { data } = await apiClient.get<TableauDeBord>('/statistiques')
  return data
}

export async function obtenirEvolution(mois = 6): Promise<PointEvolution[]> {
  const { data } = await apiClient.get<PointEvolution[]>('/statistiques/evolution', { params: { mois } })
  return data
}

/** Export CSV (AM2) — télécharge le fichier renvoyé par l’API. */
export async function telechargerExportStatistiquesCsv(): Promise<void> {
  const { data, headers } = await apiClient.get<Blob>('/statistiques/export', {
    responseType: 'blob',
  })
  const disposition = headers['content-disposition'] as string | undefined
  let nomFichier = 'statistiques-passerelle.csv'
  const match = disposition?.match(/filename="?([^";\n]+)"?/i)
  if (match?.[1]) {
    nomFichier = match[1]
  }
  const url = URL.createObjectURL(data)
  const lien = document.createElement('a')
  lien.href = url
  lien.download = nomFichier
  lien.click()
  URL.revokeObjectURL(url)
}