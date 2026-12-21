# À vérifier avec une vraie base Supabase

Checklist des validations qui nécessitent PostgreSQL (Flyway + `ddl-auto=validate`).  
En local sans base, on se limite à `./mvnw.cmd -q verify` avec le profil `test` (sans JDBC).

## Phase 2 — Schéma & JPA

- [ ] Démarrage de l’API avec `.env` renseigné (`DB_URL` Session pooler port **5432**, `sslmode=require`).
- [ ] Flyway applique `V1__schema_initial.sql` dans le schéma `app` sans erreur.
- [ ] Hibernate `ddl-auto=validate` : alignement entités ↔ tables (colonnes, types `text[]`, `jsonb`, contraintes `CHECK`, uniques).
- [ ] Contrainte d’unicité e-mail (`lower(email)`) et anti-doublon candidature `(offre_id, candidat_id)`.
- [ ] Règles `ON DELETE` (CASCADE documents/étapes/réponses ; RESTRICT ailleurs) via tests manuels ou scripts SQL.
- [ ] Pool Hikari (max 3) stable avec plusieurs postes de dev sur la même instance.

## Phases suivantes (à compléter)

_Les entrées des phases 3 et 4 seront ajoutées à la validation de chaque phase._