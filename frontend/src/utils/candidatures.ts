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
/** Ton de pastille associé à chaque statut (maquette « Statuts »). */
export const TONS_STATUT_CANDIDATURE: Record<StatutCandidature, 'neutre' | 'selection' | 'encours' | 'valide' | 'refus'> = {
  RECUE: 'neutre',
  EN_COURS: 'selection',
  ENTRETIEN: 'encours',
  ACCEPTEE: 'valide',
  REJETEE: 'refus',
  RETIREE: 'neutre',
}

/** Libellés vus par le candidat (plus parlants que les statuts internes). */
export const LIBELLES_STATUT_CANDIDAT: Record<StatutCandidature, string> = {
  RECUE: 'Envoyée',
  EN_COURS: 'En cours d’examen',
  ENTRETIEN: 'Entretien',
  ACCEPTEE: 'Acceptée',
  REJETEE: 'Non retenue',
  RETIREE: 'Retirée',
}

/**
 * Les quatre étapes du parcours d'une candidature (Reçue, Examen, Entretien, Décision)
 * avec l'état de chacune, pour la frise.
 */
export function parcoursCandidature(statut: StatutCandidature) {
  const rang: Record<StatutCandidature, number> = { RECUE: 0, EN_COURS: 1, ENTRETIEN: 2, ACCEPTEE: 3, REJETEE: 3, RETIREE: 3 }
  const r = rang[statut]
  const fini = statut === 'ACCEPTEE' || statut === 'REJETEE' || statut === 'RETIREE'
  const libelles = ['Reçue', 'Examen', 'Entretien', statut === 'ACCEPTEE' ? 'Acceptée' : statut === 'REJETEE' ? 'Non retenue' : statut === 'RETIREE' ? 'Retirée' : 'Décision']
  return libelles.map((libelle, i) => {
    let etat: 'fait' | 'encours' | 'avenir' | 'arret' = i < r ? 'fait' : i === r ? 'encours' : 'avenir'
    if (fini && i === 3) etat = statut === 'ACCEPTEE' ? 'fait' : 'arret'
    return { libelle, etat }
  })
}
