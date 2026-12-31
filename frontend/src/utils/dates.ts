/** Convertit `datetime-local` en ISO pour l'API Java (OffsetDateTime). */
export function dateHeureLocaleVersApi(valeur: string): string {
  return new Date(valeur).toISOString()
}

/** Valeur par défaut pour `datetime-local` (ex. dans 7 jours). */
export function dateHeureLocaleDefaut(decalageJours = 7): string {
  const d = new Date(Date.now() + decalageJours * 86_400_000)
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset())
  return d.toISOString().slice(0, 16)
}

/** « Aujourd’hui », « Hier », « Il y a 3 jours »… à partir d'un instant ISO (publieeLe). */
export function depuis(instantIso: string, maintenant = new Date()): string {
  const instant = new Date(instantIso)
  // On compare des jours calendaires locaux, pas des tranches de 24 h.
  const date = new Date(instant.getFullYear(), instant.getMonth(), instant.getDate())
  const aujourdhui = new Date(maintenant.getFullYear(), maintenant.getMonth(), maintenant.getDate())
  const jours = Math.round((aujourdhui.getTime() - date.getTime()) / 86_400_000)
  if (jours <= 0) return 'Aujourd’hui'
  if (jours === 1) return 'Hier'
  if (jours < 30) return `Il y a ${jours} jours`
  // Formule neutre : sert aux offres, aux candidatures et aux notifications.
  return `Le ${date.toLocaleDateString('fr-FR', { day: 'numeric', month: 'long' })}`
}

/** Fin d'expérience CV (M7) : le back normalise l'en cours en `present`. */
export function libelleFinExperience(fin: string | null | undefined): string {
  if (fin == null || fin === '') return 'Aujourd’hui'
  if (fin.toLowerCase() === 'present') return 'Aujourd’hui'
  return fin
}

/** « À l’instant », « Il y a 5 min », « Il y a 3 h », puis comme depuis(). */
export function ilYa(instantIso: string, maintenant = new Date()): string {
  const minutes = Math.floor((maintenant.getTime() - new Date(instantIso).getTime()) / 60_000)
  if (minutes < 1) return 'À l’instant'
  if (minutes < 60) return `Il y a ${minutes} min`
  if (minutes < 24 * 60) return `Il y a ${Math.floor(minutes / 60)} h`
  return depuis(instantIso, maintenant)
}
