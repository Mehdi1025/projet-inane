# État du projet — tâches Mahdi (M1 à M12)

Ce dépôt documente **uniquement le périmètre Mahdi** (socle back-end, base, notifications, IA, mise en ligne).  
Les tâches des autres membres (Alaa **A1–A9**, Mohamed **F1–F12**, Amira **AM1–AM14**) figurent dans le livrable équipe *Répartition des tâches et planning* ; elles ne sont pas suivies ici.

Référence planning : semaines **S1–S7**, règle IA (clé serveur, score mots-clés sans LLM).

| ID | Tâche (libellé planning) | Dépend de | Sem. | Débloque (indicatif) | Statut | Branche / note |
|----|---------------------------|-----------|------|----------------------|--------|----------------|
| **M1** | Initialiser le back-end Spring (Java 21, Maven Wrapper), dépôt Git, packages, branches/commits, README, `.env.example` | — | S1 | Toute l’équipe | **Fait** | Socle monorepo ; Spring Boot **4** (cible projet) |
| **M2** | Projet Supabase, invitations, JDBC Session pooler **5432**, Flyway opérationnel sur l’instance partagée | M1 | S1 | Alaa (A*) | **Fait** | Projet `jyjzcsjtzhrlddvzvmkg` (eu-west-2) ; validation → [a-verifier-avec-bdd.md](a-verifier-avec-bdd.md) |
| **M3** | Schéma BDD : entités JPA, migration **V1**, statuts, doc schéma pour l’équipe | M2 | S1 | Alaa, Mohamed | **Fait** | [schema-bdd.md](schema-bdd.md), `V1__schema_initial.sql` |
| **M4** | Spring Security + JWT : inscription candidat, connexion, MDP oublié, rôles, comptes internes RH, CORS | M3 | S2 | Alaa, Mohamed | **Fait** | `auth/`, `utilisateur/` |
| **M5** | Services communs : PDF 5 Mo, stockage sécurisé, `@Async`, événements métier, `ApiError`, Swagger | M3 | S2 | Alaa | **Fait** | `stockage/`, `common/event/` |
| **M6** | Notifications : listeners sur événements, e-mails (JavaMailSender / Mailtrap), notifications in-app + API | M5, A2*, AM6* | S3–S4 | Mohamed (F10) | **Fait** (code) | `feature/M6-notifications` ; validation BDD/SMTP → [a-verifier-avec-bdd.md](a-verifier-avec-bdd.md) |
| **M7** | Extraction CV : PDFBox + structuration LLM en tâche de fond | M5, AM5*, A2* | S3–S4 | M10 | **Fait** (code) | `feature/M7-extraction-cv` — [ia-extraction-cv.md](ia-extraction-cv.md) ; `score_ia` non alimenté |
| **M8** | Score correspondance candidat/offre (mots-clés, API recruteur/RH) | AM1*, A2* | S4–S5 | Mohamed (F10) | **Fait** | `feature/M8-score-visible` — [api-score-cv.md](api-score-cv.md) ; score LLM (`score_ia`) reste lié à M7 |
| **M9** | Recommandation d’offres au candidat | M8 | S5 | Mohamed (F10) | **À faire** | `ia/` |
| **M10** | Assistant amélioration profil / lettre de motivation | M7 | S5 | Mohamed (F10) | **À faire** | `ia/` |
| **M11** | Mise en ligne, comptes démo par rôle, export BDD avant soutenance | Socle back complet | S6 | Amira (AM13) | **Partiel** | Comptes démo profil `dev` ; déploiement prod à faire |
| **M12** | Relire et fusionner les PR, dossier de conception, point technique hebdo | — | Continu | — | **En cours** | [conventions.md](conventions.md), [architecture.md](architecture.md) |

\* Dépendances **métier équipe** : le code M6 est livrable sans base réelle ; en production, les événements supposent les modules Alaa (ex. candidatures **A2**) et la config e-mail (**AM6**).

## Synthèse rapide

| Zone | Fait | Reste |
|------|------|--------|
| Socle M1–M5, M2 | OK + Supabase branchée | Invitations équipe Supabase si pas encore fait |
| Notifications M6 | Back + tests mocks | E2E avec A2 + Mailtrap sur vraie base |
| IA M7–M10 | M7 (extraction LLM), M8 (mots-clés) | Recette Mistral prod, M9–M10 |
| Infra M11 | Démo locale | Hébergement, export soutenance |
| Qualité M12 | Docs socle | Tenue continue |

Validation avec PostgreSQL réel : checklist [a-verifier-avec-bdd.md](a-verifier-avec-bdd.md).