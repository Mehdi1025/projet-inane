import type { Offre, StatutOffre, TypeContrat } from '@/types'

export const LIBELLES_STATUT_OFFRE: Record<StatutOffre, string> = {
  BROUILLON: 'Brouillon',
  PUBLIEE: 'Publiée',
  CLOTUREE: 'Clôturée',
  ARCHIVEE: 'Archivée',
}

export const LIBELLES_CONTRAT: Record<TypeContrat, string> = {
  CDI: 'CDI',
  CDD: 'CDD',
  STAGE: 'Stage',
  ALTERNANCE: 'Alternance',
  FREELANCE: 'Freelance',
}

const kEuros = (montant: number) => `${Math.round(montant / 1000)} k€`

/** « 38 à 45 k€ », « dès 38 k€ », « jusqu’à 45 k€ » ou null si aucun salaire. */
export function fourchetteSalaire(offre: Pick<Offre, 'salaireMin' | 'salaireMax'>): string | null {
  const { salaireMin: min, salaireMax: max } = offre
  if (min != null && max != null) return `${Math.round(min / 1000)} à ${kEuros(max)}`
  if (min != null) return `dès ${kEuros(min)}`
  if (max != null) return `jusqu’à ${kEuros(max)}`
  return null
}
