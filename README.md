# Recrutement & Onboarding

Monorepo pour la gestion du recrutement et de l'onboarding (équipe de 4 étudiants).  
**Back-end** : Java 21, Spring Boot 4, PostgreSQL (Supabase). **Front** : Vue 3, Vite, TypeScript, PrimeVue 4.

## Prérequis

| Outil | Version |
|-------|---------|
| Java | **21** |
| Node.js | **22** LTS (fichier `.nvmrc` à la racine) |
| Git | récent |

Maven est fourni via le wrapper (`backend/mvnw.cmd`). Aucun Docker requis pour le développement local.

## Démarrage en 5 étapes

1. **Cloner** le dépôt et ouvrir la racine du monorepo.

2. **Copier** `.env.example` vers `.env` à la **racine** du projet (à côté de `backend/` et `frontend/`).

3. **Renseigner** au minimum dans `.env` :
   - `JWT_SECRET` — au moins **32 caractères** aléatoires (obligatoire pour démarrer l’API)
   - `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` — JDBC Supabase **Session pooler**, port **5432** (voir commentaires dans `.env.example`)
   - `DEMO_PASSWORD` — mot de passe des comptes de démo (profil `dev`, optionnel mais pratique)

4. **Lancer l’API** :

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

5. **Lancer le front** (autre terminal) :

```powershell
cd frontend
npm install
npm run dev
```

Le front appelle l’API via le proxy Vite (`/api` → `http://localhost:8080`).

## URLs utiles

| Ressource | URL |
|-----------|-----|
| Application (dev) | http://localhost:5173 |
| Santé API | http://localhost:8080/api/health |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |

## Comptes de démo (profil `dev`)

Créés au démarrage si `DEMO_PASSWORD` est défini dans `.env` :

| E-mail | Rôle |
|--------|------|
| `rh@demo.fr` | RH |
| `recruteur@demo.fr` | RECRUTEUR |
| `candidat@demo.fr` | CANDIDAT |

Mot de passe : valeur de `DEMO_PASSWORD`.

## Base Supabase

L’instance PostgreSQL partagée (Supabase) est branchée pour le développement : JDBC **Session pooler**, port **5432**, schéma Flyway `app`. Renseigner `DB_URL`, `DB_USERNAME` et `DB_PASSWORD` dans `.env` — **demander les identifiants à Mahdi en message privé** (ne pas les committer).

Sans `DB_*` valides, le démarrage de l’API échouera sur la datasource. Les tests back-end passent sans base : `cd backend` puis `.\mvnw.cmd -q verify` (profil `test`). Validation sur vraie base : **[docs/a-verifier-avec-bdd.md](docs/a-verifier-avec-bdd.md)**.

## Documentation

| Document | Contenu |
|----------|---------|
| [docs/architecture.md](docs/architecture.md) | Vue d’ensemble, schéma Mermaid, modules Mahdi M1–M12 |
| [docs/conventions.md](docs/conventions.md) | Git, commits, Flyway, API, événements |
| [docs/schema-bdd.md](docs/schema-bdd.md) | Schéma PostgreSQL (`app`) |
| [docs/etat-du-projet.md](docs/etat-du-projet.md) | **Suivi Mahdi M1–M12** (planning, dépendances, statut) |
| [docs/a-verifier-avec-bdd.md](docs/a-verifier-avec-bdd.md) | Tests à faire quand Supabase est disponible |
| [docs/ia-extraction-cv.md](docs/ia-extraction-cv.md) | API analyse CV IA (M7, recruteur/RH) |
| [docs/api-score-cv.md](docs/api-score-cv.md) | API score mots-clés CV/offre (M8) |

## Commandes utiles

```powershell
# Back-end — compilation et tests (sans base)
cd backend
.\mvnw.cmd -q verify

# Front — build et lint
cd frontend
npm run build
npm run lint
```