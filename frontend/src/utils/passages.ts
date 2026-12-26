import type { StatutPassageTest } from '@/types'

export const LIBELLES_STATUT_PASSAGE: Record<StatutPassageTest, string> = {
  ENVOYE: 'À passer',
  EN_COURS: 'En cours',
  TERMINE: 'Terminé',
  EXPIRE: 'Expiré',
}