# Conventions d'équipe

Règles communes pour tout le monorepo **Recrutement & Onboarding**.

## Git — branches

- Une fonctionnalité = une branche : `feature/<ID>-<sujet>`  
  Exemples : `feature/A2-candidatures`, `feature/F3-offres-front`, `docs/M12-conventions`.
- **Ne jamais pousser directement sur `main`.** Les intégrations passent par pull request et revue.
- Branches de documentation : préfixe `docs/` (ex. `docs/M12-conventions`).

## Git — commits

Format : **`type(module): message`**

| `type` | Usage |
|--------|--------|
| `feat` | Nouvelle fonctionnalité |
| `fix` | Correction de bug |
| `refactor` | Refactoring sans changement fonctionnel |
| `docs` | Documentation uniquement |
| `test` | Tests |

Exemples :

- `feat(offre): publier une offre en brouillon`
- `fix(auth): harmoniser les réponses de connexion`
- `docs(readme): ajouter les comptes de démo`

`module` = nom court du domaine (`auth`, `offre`, `candidature`, `frontend`, etc.).

## Base de données — Flyway

- Toutes les tables métier vivent dans le schéma PostgreSQL **`app`** (pas `public`).
- Toute évolution de schéma = **nouveau** fichier de migration :  
  `backend/src/main/resources/db/migration/V<n>__<description>.sql`  
  (`V2__…`, `V3__…`, jamais réutiliser un numéro déjà fusionné).
- **Interdit** : modifier une migration déjà sur `main`, ou éditer le schéma à la main dans Supabase.
- Hibernate est en `ddl-auto: validate` : le schéma est piloté **uniquement** par Flyway.

## API — contrat avant implémentation

Pour chaque nouveau module ou endpoint métier :

1. Définir les **DTO** (requête / réponse) et les exposer dans **Swagger** (`/v3/api-docs`).
2. Faire valider le contrat (PR ou revue) **avant** d’implémenter la logique métier complète.

## Back-end — couches

```
Contrôleur → Service → Repository
```

- **Aucune logique métier** dans les contrôleurs (validation `@Valid`, délégation au service, codes HTTP).
- Les **entités JPA ne sortent jamais** de l’API : toujours mapper vers des **DTO**.
- Vérifier les **autorisations** dans les services ou via `@PreAuthorize` sur les contrôleurs ; ne jamais se fier au seul front.

## Fichiers et événements

- Tous les fichiers (PDF, pièces jointes) passent par **`FileStorageService`** (`stockage/`) : pas de dossiers servis en statique.
- Les effets de bord inter-modules (notifications, e-mails, IA asynchrone) passent par les **événements** du package `common/event/`, publiés depuis les services et consommés par des listeners (ex. `notification/`).

## Front-end

- Structure par rôle : `views/public`, `views/candidat`, `views/recruteur`, `views/rh`.
- Appels API centralisés dans `src/api/` ; état d’auth dans Pinia (`stores/auth.ts`).
- Proxy dev : `/api` → port 8080 (voir `frontend/vite.config.ts`).

## Langue

- Interface et domaine en **français**.
- Noms de tables, colonnes, packages et champs Java **sans accents** (ex. `mot_de_passe_hash`, `onboarding_actif`).