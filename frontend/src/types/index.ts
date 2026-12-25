export type Role = 'RH' | 'RECRUTEUR' | 'CANDIDAT'

export interface Utilisateur {
  id: string
  email: string
  prenom: string
  nom: string
  telephone: string | null
  role: Role
  actif: boolean
  onboardingActif: boolean
}

export interface AuthResponse {
  token: string
  utilisateur: Utilisateur
}

export interface ApiError {
  timestamp: string
  status: number
  code: string
  message: string
  details: string[]
}
// --- Offres (contrat : OffreResponse, OffrePubliqueController — A1) ---

export type TypeContrat = 'CDI' | 'CDD' | 'STAGE' | 'ALTERNANCE' | 'FREELANCE'
export type StatutOffre = 'BROUILLON' | 'PUBLIEE' | 'CLOTUREE' | 'ARCHIVEE'

export interface Offre {
  id: string
  titre: string
  description: string
  lieu: string
  typeContrat: TypeContrat
  salaireMin: number | null
  salaireMax: number | null
  competences: string[]
  statut: StatutOffre
  recruteurId: string
  recruteurNom: string
  publieeLe: string | null
  createdAt: string
  updatedAt: string
}

/** Page renvoyée par Spring Data (Page<T>). */
export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}
