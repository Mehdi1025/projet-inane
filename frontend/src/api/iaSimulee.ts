import type { AssistantProfil, Offre, RecommandationOffre } from '@/types'

// Données d'exemple pour M9 et M10, en attendant les endpoints de Mahdi.

function offre(id: string, titre: string, lieu: string, typeContrat: Offre['typeContrat'], min: number | null, max: number | null, competences: string[], jours: number): Offre {
  const publieeLe = new Date(Date.now() - jours * 86_400_000).toISOString()
  return {
    id,
    titre,
    description: '',
    lieu,
    typeContrat,
    salaireMin: min,
    salaireMax: max,
    competences,
    statut: 'PUBLIEE',
    recruteurId: 'exemple',
    recruteurNom: 'Exemple',
    publieeLe,
    createdAt: publieeLe,
    updatedAt: publieeLe,
  }
}

export const RECOMMANDATIONS_SIMULEES: RecommandationOffre[] = [
  {
    offre: offre('exemple-1', 'Développeur full-stack (H/F)', 'Mulhouse', 'CDI', 38000, 45000, ['Vue.js', 'Spring Boot', 'SQL', 'Docker'], 3),
    competencesCommunes: ['Vue.js', 'Spring Boot', 'SQL'],
    competencesAAcquerir: ['Docker'],
    raison: 'Votre CV mentionne Vue.js, Spring Boot et SQL, demandés sur ce poste.',
  },
  {
    offre: offre('exemple-2', 'Développeur front-end (H/F)', 'Strasbourg', 'CDI', 36000, 42000, ['Vue.js', 'TypeScript', 'Tests'], 5),
    competencesCommunes: ['Vue.js', 'TypeScript'],
    competencesAAcquerir: ['Tests'],
    raison: 'Deux des trois compétences attendues figurent dans votre CV.',
  },
  {
    offre: offre('exemple-3', 'Chef de projet digital (H/F)', 'Mulhouse', 'ALTERNANCE', null, null, ['Scrum', 'Jira'], 8),
    competencesCommunes: ['Scrum'],
    competencesAAcquerir: ['Jira'],
    raison: 'Votre expérience en méthode Scrum correspond à ce poste.',
  },
]

export const ASSISTANT_SIMULE: AssistantProfil = {
  offreId: 'exemple-1',
  offreTitre: 'Développeur full-stack (H/F)',
  conseils: [
    {
      type: 'COMPETENCE',
      titre: 'Ajoutez Docker à vos compétences',
      detail: 'L’offre le demande. Si vous l’avez déjà utilisé, même en projet, citez-le avec le contexte.',
    },
    {
      type: 'EXPERIENCE',
      titre: 'Chiffrez votre dernière expérience',
      detail: 'Indiquez le nombre d’écrans, d’utilisateurs ou la durée du projet pour rendre le résultat concret.',
    },
    {
      type: 'LETTRE',
      titre: 'Reliez votre lettre au poste',
      detail: 'Commencez par la mission qui vous intéresse, puis montrez une réalisation qui y répond.',
    },
  ],
  brouillonLettre:
    'Madame, Monsieur,\n\nLe poste de développeur full-stack m’intéresse parce qu’il associe Vue.js et Spring Boot, deux technologies que j’utilise en projet. J’ai récemment développé une application de recrutement en équipe, du front-end aux API REST.\n\nJe serais heureux d’échanger avec vous sur vos besoins.\n\nCordialement',
}
