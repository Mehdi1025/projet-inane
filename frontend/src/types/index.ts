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