# API — score de correspondance CV / offre (M8)

Document pour l’affichage côté recruteur / RH (**F10**). Le candidat **ne doit jamais** voir `scoreCv` ni `scoreTests` (voir FAQ RGPD AM9) : ces champs sont absents ou à `null` sur les réponses candidat.

## Où récupérer le score

| Méthode | Route | Rôles |
|---------|-------|--------|
| GET | `/api/candidatures/offre/{offreId}` | RH, RECRUTEUR |
| GET | `/api/candidatures/{id}` | RH, RECRUTEUR (candidat : pas de `scoreCv`) |
| POST | `/api/candidatures/{id}/score/recalculer` | RH, RECRUTEUR — recalcul synchrone (candidatures anciennes ou démo) |

Le calcul initial est **asynchrone** après dépôt : tant qu’aucune ligne n’existe en base, `scoreCv` vaut `null` → afficher **« Score en cours de calcul »**.

## Affichage conseillé

| Cas | UI suggérée |
|-----|----------------|
| `scoreCv == null` | « Score en cours de calcul » |
| `statut === 'CALCULE'` | Pourcentage + « X compétences sur Y » + puces trouvées / manquantes |
| `statut === 'SANS_COMPETENCES'` | « Pas de compétences sur l’offre » (pas de pourcentage) |
| `statut === 'CV_ILLISIBLE'` | « CV illisible, à lire manuellement » + liste des compétences attendues (`competencesManquantes`) |

Bouton **Recalculer** → `POST /api/candidatures/{id}/score/recalculer`, puis rafraîchir la candidature.

Le score est une **aide à la décision** du recruteur, pas une décision automatique.

## Exemples JSON — `GET /api/candidatures/{id}`

Champs communs fictifs ; seul `scoreCv` change selon le cas.

### `scoreCv: null` (calcul pas encore terminé)

```json
{
  "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "offreId": "b2c3d4e5-f6a7-8901-bcde-f12345678901",
  "offreTitre": "Développeur front-end Vue.js",
  "candidatId": "c3d4e5f6-a7b8-9012-cdef-123456789012",
  "candidatNom": "Léa Marchand",
  "candidatEmail": "lea@example.fr",
  "statut": "RECUE",
  "lettreTexte": null,
  "lettrePdf": false,
  "consentementLe": "2026-12-27T10:00:00Z",
  "createdAt": "2026-12-27T10:00:00Z",
  "updatedAt": "2026-12-27T10:00:00Z",
  "scoreTests": null,
  "scoreCv": null
}
```

### `statut: CALCULE`

```json
{
  "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "offreId": "b2c3d4e5-f6a7-8901-bcde-f12345678901",
  "offreTitre": "Développeur front-end Vue.js",
  "candidatId": "c3d4e5f6-a7b8-9012-cdef-123456789012",
  "candidatNom": "Léa Marchand",
  "candidatEmail": "lea@example.fr",
  "statut": "RECUE",
  "lettreTexte": null,
  "lettrePdf": false,
  "consentementLe": "2026-12-27T10:00:00Z",
  "createdAt": "2026-12-27T10:00:00Z",
  "updatedAt": "2026-12-27T10:05:00Z",
  "scoreTests": null,
  "scoreCv": {
    "score": 75,
    "statut": "CALCULE",
    "competencesTrouvees": ["Vue.js", "TypeScript", "HTML/CSS"],
    "competencesManquantes": ["Jest"],
    "explication": "Compétences trouvées : Vue.js, TypeScript, HTML/CSS. Manquantes : Jest."
  }
}
```

### `statut: SANS_COMPETENCES`

```json
{
  "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "offreId": "b2c3d4e5-f6a7-8901-bcde-f12345678901",
  "offreTitre": "Poste générique",
  "candidatId": "c3d4e5f6-a7b8-9012-cdef-123456789012",
  "candidatNom": "Léa Marchand",
  "candidatEmail": "lea@example.fr",
  "statut": "EN_COURS",
  "lettreTexte": "Motivée.",
  "lettrePdf": false,
  "consentementLe": "2026-12-27T10:00:00Z",
  "createdAt": "2026-12-27T10:00:00Z",
  "updatedAt": "2026-12-27T11:00:00Z",
  "scoreTests": 82.5,
  "scoreCv": {
    "score": null,
    "statut": "SANS_COMPETENCES",
    "competencesTrouvees": [],
    "competencesManquantes": [],
    "explication": "Aucune compétence attendue sur l'offre : pas de score."
  }
}
```

### `statut: CV_ILLISIBLE`

```json
{
  "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "offreId": "b2c3d4e5-f6a7-8901-bcde-f12345678901",
  "offreTitre": "Développeur front-end Vue.js",
  "candidatId": "c3d4e5f6-a7b8-9012-cdef-123456789012",
  "candidatNom": "Karim Belkacem",
  "candidatEmail": "karim@example.fr",
  "statut": "RECUE",
  "lettreTexte": null,
  "lettrePdf": true,
  "consentementLe": "2026-12-27T10:00:00Z",
  "createdAt": "2026-12-27T10:00:00Z",
  "updatedAt": "2026-12-27T10:02:00Z",
  "scoreTests": null,
  "scoreCv": {
    "score": null,
    "statut": "CV_ILLISIBLE",
    "competencesTrouvees": [],
    "competencesManquantes": ["Vue.js", "TypeScript", "HTML/CSS", "Git", "Responsive design", "Jest"],
    "explication": "Le texte du CV n'a pas pu être lu (PDF scanné ou illisible)."
  }
}
```