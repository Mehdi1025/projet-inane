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

// --- Candidatures (CandidatureResponse — A2) ---

export type StatutCandidature =
  | 'RECUE'
  | 'EN_COURS'
  | 'ENTRETIEN'
  | 'ACCEPTEE'
  | 'REJETEE'
  | 'RETIREE'

/** Score de correspondance CV / offre (M8). Jamais renvoyé au candidat. */
export type StatutScore = 'CALCULE' | 'SANS_COMPETENCES' | 'CV_ILLISIBLE'

export interface ScoreCv {
  score: number | null
  statut: StatutScore
  competencesTrouvees: string[]
  competencesManquantes: string[]
  explication: string
}

/** Analyse structurée du CV (M7). Jamais exposée au candidat. */
export type StatutAnalyseCv = 'EN_ATTENTE' | 'TERMINEE' | 'ECHEC'

export interface ExperienceCv {
  poste: string
  entreprise: string
  debut: string | null
  fin: string | null
  description: string | null
}

export interface FormationCv {
  diplome: string
  etablissement: string | null
  annee: string | null
}

export interface AnalyseCv {
  statut: StatutAnalyseCv
  competences: string[]
  experiences: ExperienceCv[]
  formations: FormationCv[]
  misAJourLe: string
}

export interface Candidature {
  id: string
  offreId: string
  offreTitre: string
  candidatId: string
  candidatNom: string
  candidatEmail: string
  statut: StatutCandidature
  lettreTexte: string | null
  lettrePdf: boolean
  consentementLe: string
  createdAt: string
  updatedAt: string
  scoreTests: number | null
  scoreCv: ScoreCv | null
}

// --- Commentaires internes (contrat : CommentaireResponse) ---

/** Note interne d'un recruteur / RH sur une candidature. Jamais visible par le candidat. */
export interface CommentaireCandidature {
  id: string
  candidatureId: string
  auteurId: string
  auteurNom: string
  /** Étape de la candidature au moment où la note a été écrite. */
  statutCandidature: StatutCandidature
  contenu: string
  createdAt: string
}

// --- Statistiques (A8) ---

export interface TableauDeBord {
  offres: { total: number; parStatut: Record<StatutOffre, number> }
  candidatures: {
    total: number
    parStatut: Record<StatutCandidature, number>
    tauxConversion: number
    tauxRejet: number
  }
  onboarding: { enCours: number; termines: number; progressionMoyenne: number }
  parOffre: {
    offreId: string
    titre: string
    statut: StatutOffre
    candidatures: number
    acceptees: number
    tauxConversion: number
  }[]
}

export interface PointEvolution {
  mois: string
  candidatures: number
}

// --- Onboarding (A4) ---

export type StatutDossierOnboarding = 'EN_COURS' | 'TERMINE'
export type StatutDocumentOnboarding = 'ATTENDU' | 'DEPOSE' | 'VALIDE' | 'REFUSE'

export interface EtapeOnboarding {
  id: string
  ordre: number
  libelle: string
  description: string
  terminee: boolean
  termineeLe: string | null
}

export interface DocumentOnboarding {
  id: string
  libelle: string
  statut: StatutDocumentOnboarding
  fichierDepose: boolean
  commentaireRh: string | null
  validePar: string | null
  deposeLe: string | null
  valideLe: string | null
}

export interface DossierOnboarding {
  id: string
  candidatureId: string
  poste: string
  employeId: string
  employeNom: string
  employeEmail: string
  mentorId: string | null
  mentorNom: string | null
  dateArrivee: string | null
  statut: StatutDossierOnboarding
  progression: number
  documentsValides: number
  documentsTotal: number
  etapes: EtapeOnboarding[]
  documents: DocumentOnboarding[]
  createdAt: string
}

/** Étape du modèle copiée dans chaque nouveau dossier (contrat : ModeleEtapeResponse). */
export interface ModeleEtapeOnboarding {
  id: string
  ordre: number
  libelle: string
  description: string | null
}

// --- Entretiens (A3) ---

export type StatutEntretien = 'PLANIFIE' | 'TERMINE' | 'ANNULE'

export interface Entretien {
  id: string
  candidatureId: string
  offreId: string
  offreTitre: string
  candidatNom: string
  organisateurId: string
  organisateurNom: string
  debut: string
  fin: string
  dureeMinutes: number
  lieu: string | null
  lienVisio: string | null
  statut: StatutEntretien
  participants: string[]
}

// --- Tests (A5) ---

export interface TestEvaluation {
  id: string
  titre: string
  description: string
  dureeMinutes: number
  nombreQuestions: number
  pointsTotal: number
  auteurNom: string
  createdAt: string
}

export type TypeQuestion = 'QCM' | 'OUVERTE' | 'PERSONNALITE'

export type StatutPassageTest = 'ENVOYE' | 'EN_COURS' | 'TERMINE' | 'EXPIRE'

export interface PassageTest {
  id: string
  testId: string
  testTitre: string
  dureeMinutes: number
  candidatureId: string
  candidatNom: string | null
  offreTitre: string | null
  dateLimite: string
  debutLe: string | null
  finPrevue: string | null
  finLe: string | null
  statut: StatutPassageTest
  scoreAuto: number | null
  scoreManuel: number | null
  scoreTotal: number | null
}

export interface QuestionBanque {
  id: string
  type: TypeQuestion
  enonce: string
  points: number
}

export interface CopieCandidat {
  passageId: string
  titre: string
  description: string
  dureeMinutes: number
  debutLe: string
  finPrevue: string
  questions: {
    id: string
    ordre: number
    type: TypeQuestion
    enonce: string
    points: number
    choix: { id: string; libelle: string }[]
  }[]
}

/** Copie complète recruteur (A7) — correction manuelle des questions ouvertes. */
export interface QuestionCorrigee {
  questionId: string
  ordre: number
  type: TypeQuestion
  enonce: string
  points: number
  choix: { id: string; libelle: string; correct: boolean; coche: boolean }[]
  texteCandidat: string | null
  pointsObtenus: number | null
}

export interface CopieCorrigee {
  passage: PassageTest
  pointsMaxAuto: number
  pointsMaxManuel: number
  correctionManuelleTerminee: boolean
  questions: QuestionCorrigee[]
}

// --- Notifications in-app (contrat : NotificationResponse, M6) ---

export type TypeNotification =
  | 'CANDIDATURE_RECUE'
  | 'CANDIDATURE_ACCEPTEE'
  | 'CANDIDATURE_REFUSEE'
  | 'ENTRETIEN_PLANIFIE'
  | 'ENTRETIEN_MODIFIE'
  | 'TEST_A_PASSER'

export interface NotificationApp {
  id: string
  type: TypeNotification
  titre: string
  message: string
  /** URL complète du front (ex. http://localhost:5173/candidat/mes-candidatures) ou null. */
  lien: string | null
  lue: boolean
  createdAt: string
}

// --- IA côté candidat (M9, M10) : contrat proposé, en attente du back ---

export interface RecommandationOffre {
  offre: Offre
  /** Compétences de l'offre présentes dans le CV du candidat. */
  competencesCommunes: string[]
  /** Compétences de l'offre absentes du CV. */
  competencesAAcquerir: string[]
  /** Phrase courte qui explique la recommandation. */
  raison: string
}

export type TypeConseil = 'COMPETENCE' | 'EXPERIENCE' | 'LETTRE'

export interface ConseilProfil {
  type: TypeConseil
  titre: string
  detail: string
}

export interface AssistantProfil {
  offreId: string
  offreTitre: string
  conseils: ConseilProfil[]
  /** Proposition de lettre de motivation, à relire et modifier. */
  brouillonLettre: string | null
}
