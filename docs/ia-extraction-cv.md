# API — analyse structurée du CV (M7)

Document pour l’affichage côté recruteur / RH (**F10**). Le candidat **ne doit jamais** voir l’analyse IA ni le texte brut du CV (voir FAQ RGPD AM9).

## Fonctionnement

1. **Dépôt de candidature** : après commit de la transaction, `CandidatureDeposeeEvent` déclenche l’extraction en **asynchrone** (`@Async`).
2. **Court premier commit** : création ou mise à jour de `analyse_cv` avec statut `EN_ATTENTE` et `texte_brut` (PDFBox).
3. **Appel Mistral** (hors transaction, jusqu’à ~30 s) : structuration JSON (compétences, expériences, formations).
4. **Second commit** : statut `TERMINEE` ou `ECHEC`.

La colonne `texte_brut` est **stockée en base** pour audit / recalcul, mais **jamais exposée** par l’API.

Configuration (`.env`) :

| Variable | Rôle |
|----------|------|
| `AI_API_KEY` | Clé Mistral (si vide : pas d’appel LLM, analyse en `ECHEC`) |
| `AI_BASE_URL` | Défaut `https://api.mistral.ai/v1` |
| `AI_MODEL` | Défaut `mistral-small-latest` |
| `AI_TIMEOUT` | Défaut 30 s |

**RGPD démo** : CV fictifs uniquement ; ne pas envoyer de données personnelles réelles sans base légale.

## Routes

| Méthode | Route | Rôles |
|---------|-------|--------|
| GET | `/api/candidatures/{id}/analyse-cv` | RH, RECRUTEUR (recruteur = offres dont il est propriétaire) |
| POST | `/api/candidatures/{id}/analyse-cv/relancer` | RH, RECRUTEUR — relance synchrone (démo / échec) |

Contrôle d’accès : `AccesCandidatureIa` **avant** toute relance (403 sans appel Mistral si mauvaise offre ou rôle candidat).

## Affichage conseillé

| `statut` | UI suggérée |
|----------|-------------|
| `EN_ATTENTE` | « Analyse en cours » |
| `TERMINEE` | Listes compétences / expériences / formations |
| `ECHEC` | « Analyse indisponible » + bouton **Relancer** |

404 sur GET si aucune ligne `analyse_cv` (analyse pas encore démarrée — rare après fix `EN_ATTENTE` immédiat).

## Exemple JSON — `GET /api/candidatures/{id}/analyse-cv`

### `EN_ATTENTE`

```json
{
  "statut": "EN_ATTENTE",
  "competences": [],
  "experiences": [],
  "formations": [],
  "misAJourLe": "2026-12-27T12:00:00Z"
}
```

### `TERMINEE`

```json
{
  "statut": "TERMINEE",
  "competences": ["Java", "Spring Boot"],
  "experiences": [
    {
      "poste": "Développeur backend",
      "entreprise": "ACME",
      "debut": "2020",
      "fin": "present",
      "description": "API REST et PostgreSQL"
    }
  ],
  "formations": [
    {
      "diplome": "Master informatique",
      "etablissement": "Université Paris",
      "annee": "2019"
    }
  ],
  "misAJourLe": "2026-12-27T12:00:30Z"
}
```

Pas de champ `texteBrut` dans la réponse.

## Types front

Voir `frontend/src/types/index.ts` : `AnalyseCv`, `StatutAnalyseCv`, `ExperienceCv`, `FormationCv`.

## Liens

- Score mots-clés (M8) : [api-score-cv.md](api-score-cv.md) — complémentaire, calcul séparé.
- Schéma : table `analyse_cv` dans [schema-bdd.md](schema-bdd.md).
- `score_ia` sur `score_correspondance` : réservé pour une future extension (pas encore alimenté par M7).