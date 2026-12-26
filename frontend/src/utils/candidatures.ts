import type { StatutCandidature } from '@/types'

export const LIBELLES_STATUT_CANDIDATURE: Record<StatutCandidature, string> = {
  RECUE: 'Reçue',
  EN_COURS: 'En cours d’examen',
  ENTRETIEN: 'Entretien',
  ACCEPTEE: 'Acceptée',
  REJETEE: 'Non retenue',
  RETIREE: 'Retirée',
}

/** Transitions autorisées côté recruteur / RH (miroir back A2). */
export const TRANSITIONS_STATUT_CANDIDATURE: Partial<Record<StatutCandidature, StatutCandidature[]>> = {
  RECUE: ['EN_COURS', 'REJETEE'],
  EN_COURS: ['ENTRETIEN', 'ACCEPTEE', 'REJETEE'],
  ENTRETIEN: ['ACCEPTEE', 'REJETEE'],
}