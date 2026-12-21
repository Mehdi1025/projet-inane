# Architecture

Application web de recrutement et d'onboarding : visiteurs publics, candidats, recruteurs et RH.

## Schéma global

```mermaid
flowchart LR
  subgraph client [Navigateur]
    Vue[Vue 3 + Vite]
  end

  subgraph serveur [Back-end Spring Boot 4]
    API[API REST /api]
    Sec[JWT + Spring Security]
    FS[FileStorageService]
    EVT[Événements métier]
    API --> Sec
    API --> FS
    API --> EVT
  end

  subgraph donnees [Données et services externes]
    PG[(PostgreSQL Supabase\nschéma app)]
    SMTP[SMTP / Mailtrap]
    IA[API IA externe]
    DISK[(Stockage fichiers local\nSTORAGE_PATH)]
  end

  Vue -->|HTTPS / proxy /api| API
  API --> PG
  API --> SMTP
  API --> IA
  FS --> DISK
  EVT -.->|listeners async| API
```

- **Front** : SPA Vue 3, PrimeVue 4, Axios (JWT dans l’en-tête `Authorization`).
- **Back** : monolithe modulaire `com.recrutement.*`, stateless, migrations Flyway.
- **Fichiers** : disque local sous `STORAGE_PATH` ; accès contrôlé via l’API (jamais de static mapping).

## Tâches Mahdi (périmètre technique)

| ID | Tâche | Statut | Rappel architecture |
|----|--------|--------|------------------------|
| **M1** | Initialisation | Fait | Monorepo, Spring Boot 4, `/api`, `.env`, doc de base |
| **M2** | Projet Supabase + connexion | À faire | Instance partagée, JDBC Session pooler (port 5432), `.env` équipe |
| **M3** | Schéma Flyway + JPA | Fait | Schéma `app`, `V1__schema_initial.sql`, entités alignées |
| **M4** | Auth JWT + utilisateurs RH | Fait | Resource server HS256, `auth/`, `utilisateur/` |
| **M5** | Services communs | Fait | `ApiError`, `FileStorageService`, async, `common/event/` |
| **M6** | Notifications | À faire | `notification/` — e-mail SMTP + in-app, listeners après commit |
| **M7** | Extraction des CV | À faire | `ia/` — `analyse_cv`, PDF + API IA |
| **M8** | Score de correspondance | À faire | `ia/` — `score_correspondance` |
| **M9** | Recommandation d'offres | À faire | `ia/` — logique de recommandation |
| **M10** | Assistant d'amélioration du profil | À faire | `ia/` — suggestions profil candidat |
| **M11** | Mise en ligne + comptes de démo | À faire | Déploiement, `DEMO_PASSWORD`, profil `dev` / prod |
| **M12** | Relecture et conventions | En continu | Conventions, architecture, revues, [conventions.md](conventions.md) |

## Références

- Schéma SQL : [schema-bdd.md](schema-bdd.md)
- Conventions : [conventions.md](conventions.md)
- Suivi : [etat-du-projet.md](etat-du-projet.md)