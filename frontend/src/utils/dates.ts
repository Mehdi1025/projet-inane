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
  return `Publiée le ${date.toLocaleDateString('fr-FR', { day: 'numeric', month: 'long' })}`
}
