# Schéma base de données (`app`)

PostgreSQL hébergé sur Supabase. Le schéma `app` isole les tables de l’API REST auto-exposée sur `public`.

Migrations Flyway : `backend/src/main/resources/db/migration/` — `V1__schema_initial.sql`, `V2__score_correspondance_detail.sql` (M8).

## Diagramme

```mermaid
erDiagram
    utilisateur ||--o{ jeton_reinitialisation : possede
    utilisateur ||--o{ offre : recrute
    utilisateur ||--o{ candidature : postule
    utilisateur ||--o{ commentaire : redige
    utilisateur ||--o{ entretien : organise
    utilisateur ||--o{ entretien_participant : participe
    utilisateur ||--o{ notification : recoit
    utilisateur ||--o{ dossier_onboarding : employe
    utilisateur ||--o{ question : auteur
    utilisateur ||--o{ test : auteur

    offre ||--o{ candidature : recoit
    candidature ||--o{ commentaire : historise
    candidature ||--o{ entretien : planifie
    candidature ||--o| analyse_cv : analyse
    candidature ||--o| score_correspondance : score
    candidature ||--o| dossier_onboarding : debouche
    candidature ||--o{ passage_test : evalue

    entretien ||--o{ entretien_participant : inclut
    dossier_onboarding ||--o{ document_onboarding : contient
    dossier_onboarding ||--o{ etape_onboarding : checklist

    question ||--o{ choix_question : options
    test ||--o{ test_question : contient
    question ||--o{ test_question : liee
    test ||--o{ passage_test : assigne
    passage_test ||--o{ reponse : enregistre
    question ||--o{ reponse : concerne
    choix_question ||--o{ reponse : choisie
```

## Tables

| Table | Rôle |
|-------|------|
| **utilisateur** | Comptes RH, recruteurs et candidats (auth, profil, rôles, onboarding actif). |
| **jeton_reinitialisation** | Jetons hashés pour la réinitialisation de mot de passe (expiration, usage unique). |
| **offre** | Offres d’emploi publiées par un recruteur (contrat, compétences, statut de publication). |
| **candidature** | Dépôt candidat sur une offre (CV, lettre, consentement RGPD, statut pipeline). |
| **commentaire** | Fil interne sur une candidature, avec le statut au moment du commentaire. |
| **entretien** | Créneaux d’entretien liés à une candidature (lieu, visio, statut). |
| **entretien_participant** | Participants additionnels à un entretien (clé composite). |
| **notification** | Notifications in-app pour un destinataire (type, lien, lu/non lu). |
| **analyse_cv** | Résultat d’extraction IA d’un CV (texte, JSON compétences/expériences/formations). |
| **score_correspondance** | Score mots-clés (M8), futur score IA (M7), statut de calcul et listes de compétences. Voir détail ci-dessous. |
| **dossier_onboarding** | Dossier d’intégration d’un candidat accepté (mentor, date d’arrivée). |
| **document_onboarding** | Pièces à fournir / déposer / valider dans le dossier. |
| **modele_etape_onboarding** | Modèle réutilisable d’étapes de checklist. |
| **etape_onboarding** | Étapes concrètes d’un dossier (ordre, terminée ou non). |
| **question** | Banque de questions (QCM, ouverte, personnalité). |
| **choix_question** | Réponses possibles pour une question QCM. |
| **test** | Évaluation composée de questions (durée, auteur). |
| **test_question** | Association test ↔ question avec ordre (clé composite). |
| **passage_test** | Invitation / session de test pour une candidature. |
| **reponse** | Réponses du candidat lors d’un passage de test. |

## Table `score_correspondance` (M8, migration V2)

Une ligne par candidature (`candidature_id` UNIQUE). Contraintes : `score_mots_cles` entre 0 et 100 si présent ; `statut` ∈ `CALCULE`, `SANS_COMPETENCES`, `CV_ILLISIBLE` ; `(statut = CALCULE) ⇔ (score_mots_cles IS NOT NULL)`.

| Colonne | Type | Description |
|---------|------|-------------|
| `score_mots_cles` | INTEGER NULL | Pourcentage 0–100 si `statut = CALCULE`, sinon NULL. |
| `score_ia` | INTEGER NULL | Réservé M7 (LLM), 0–100. |
| `statut` | VARCHAR(20) NOT NULL | Résultat du calcul mots-clés (défaut historique `CALCULE`). |
| `competences_trouvees` | TEXT[] NOT NULL | Libellés référentiel trouvés dans le CV. |
| `competences_manquantes` | TEXT[] NOT NULL | Libellés attendus non trouvés (ou toutes si CV illisible). |
| `explication` | TEXT | Texte lisible (legacy + fallback UI). |