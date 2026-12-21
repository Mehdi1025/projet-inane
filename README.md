# Recrutement & Onboarding

Monorepo — API Spring Boot 4 + front Vue 3 (en cours d'initialisation).

## Prérequis

- Java 21
- Node.js 22 LTS (voir `.nvmrc` à la phase front-end)
- PostgreSQL sur Supabase (chaîne JDBC Session pooler, port **5432**)

## Démarrage rapide (back-end)

1. Cloner le dépôt.
2. Copier `.env.example` vers `.env` à la racine et renseigner les variables.
3. Lancer l'API :

```bash
cd backend
./mvnw spring-boot:run
```

## URLs utiles (une fois l'API démarrée)

| Ressource | URL |
|-----------|-----|
| Santé | http://localhost:8080/api/health |
| Swagger UI | http://localhost:8080/swagger-ui.html |

## Documentation

- [architecture.md](docs/architecture.md)
- [conventions.md](docs/conventions.md)
- [schema-bdd.md](docs/schema-bdd.md) (schéma Flyway — phase 2)