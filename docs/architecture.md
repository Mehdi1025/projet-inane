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

## Tâches Mahdi (M1 à M12 uniquement)

Suivi détaillé (dépendances, semaines, statut) : [etat-du-projet.md](etat-du-projet.md).

| ID | Module / composant | Statut |
|----|----------------------|--------|
| **M1** | Monorepo, Spring Boot 4, `/api`, racine `.env` | Fait |
| **M2** | Supabase partagée + Flyway sur l’instance | Fait |
| **M3** | Schéma `app`, Flyway `V1`, entités JPA | Fait |
| **M4** | `auth/`, `utilisateur/` — JWT HS256, rôles | Fait |
| **M5** | `stockage/`, `common/` — fichiers, async, événements, OpenAPI | Fait |
| **M6** | `notification/` — `TransactionalEventListener(AFTER_COMMIT)` + `@Async`, persistance `REQUIRES_NEW`, Thymeleaf + `MAIL_*`, API `/api/notifications` | Fait (code) |
| **M7** | `ia/extraction/` — PDFBox, Mistral, API `/analyse-cv`, async après dépôt | Fait (code) |
| **M8** | `ia/` — score mots-clés CV/offre | Fait |
| **M9–M10** | `ia/` — recommandations, assistant profil | À faire |
| **M11** | Déploiement, `DEMO_PASSWORD`, export BDD | Partiel (démo locale) |
| **M12** | Docs, conventions, revues | En cours |

Flux notifications (M6) :

```mermaid
sequenceDiagram
  participant S as Service métier (ex. candidature)
  participant B as Transaction métier
  participant E as common/event
  participant L as NotificationEvenementListener
  participant N as notification/

  S->>B: commit
  B->>E: publish
  B-->>B: AFTER_COMMIT
  L->>N: REQUIRES_NEW save + e-mail @Async
```

## Références

- Schéma SQL : [schema-bdd.md](schema-bdd.md)
- Conventions : [conventions.md](conventions.md)
- Suivi : [etat-du-projet.md](etat-du-projet.md)