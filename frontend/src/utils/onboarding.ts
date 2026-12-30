import type { DocumentOnboarding, DossierOnboarding, EtapeOnboarding, StatutDocumentOnboarding } from '@/types'

export const LIBELLES_STATUT_DOCUMENT: Record<StatutDocumentOnboarding, string> = {
  ATTENDU: 'En attente du dépôt',
  DEPOSE: 'À vérifier',
  VALIDE: 'Validé',
  REFUSE: 'Refusé, nouveau dépôt attendu',
}

/** Même calcul que DossierResponse côté back : % d'étapes terminées, arrondi. */
export function progression(etapes: EtapeOnboarding[]): number {
  if (etapes.length === 0) return 0
  return Math.round((etapes.filter((e) => e.terminee).length * 100) / etapes.length)
}

/** Remplace une étape et recalcule la progression, sans recharger le dossier. */
export function avecEtape(dossier: DossierOnboarding, etape: EtapeOnboarding): DossierOnboarding {
  const etapes = dossier.etapes.map((e) => (e.id === etape.id ? etape : e))
  return { ...dossier, etapes, progression: progression(etapes) }
}

/** Remplace un document et recalcule le nombre de documents validés. */
export function avecDocument(dossier: DossierOnboarding, document: DocumentOnboarding): DossierOnboarding {
  const documents = dossier.documents.map((d) => (d.id === document.id ? document : d))
  return { ...dossier, documents, documentsValides: documents.filter((d) => d.statut === 'VALIDE').length }
}

/** Ce qui empêche encore de clôturer le dossier, en clair ; vide si tout est prêt. */
export function blocagesCloture(dossier: DossierOnboarding): string[] {
  const etapes = dossier.etapes.filter((e) => !e.terminee).length
  const documents = dossier.documents.filter((d) => d.statut !== 'VALIDE').length
  const raisons: string[] = []
  if (etapes > 0) raisons.push(`${etapes} étape${etapes > 1 ? 's' : ''} à terminer`)
  if (documents > 0) raisons.push(`${documents} document${documents > 1 ? 's' : ''} à valider`)
  return raisons
}
