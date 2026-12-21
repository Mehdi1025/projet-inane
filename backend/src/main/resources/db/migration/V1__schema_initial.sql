-- Schéma métier (hors public Supabase)
CREATE SCHEMA IF NOT EXISTS app;

-- ---------------------------------------------------------------------------
-- utilisateur
-- ---------------------------------------------------------------------------
CREATE TABLE app.utilisateur (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email               VARCHAR(320) NOT NULL,
    mot_de_passe_hash   VARCHAR(255) NOT NULL,
    prenom              VARCHAR(100) NOT NULL,
    nom                 VARCHAR(100) NOT NULL,
    telephone           VARCHAR(30),
    role                VARCHAR(20) NOT NULL,
    actif               BOOLEAN NOT NULL DEFAULT TRUE,
    onboarding_actif    BOOLEAN NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_utilisateur_role CHECK (role IN ('RH', 'RECRUTEUR', 'CANDIDAT'))
);

CREATE UNIQUE INDEX uq_utilisateur_email ON app.utilisateur (lower(email));
CREATE INDEX idx_utilisateur_role ON app.utilisateur (role);

-- ---------------------------------------------------------------------------
-- jeton_reinitialisation
-- ---------------------------------------------------------------------------
CREATE TABLE app.jeton_reinitialisation (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    utilisateur_id  UUID NOT NULL REFERENCES app.utilisateur (id) ON DELETE CASCADE,
    jeton_hash      VARCHAR(255) NOT NULL,
    expire_le       TIMESTAMPTZ NOT NULL,
    utilise         BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_jeton_reinit_utilisateur ON app.jeton_reinitialisation (utilisateur_id);

-- ---------------------------------------------------------------------------
-- offre
-- ---------------------------------------------------------------------------
CREATE TABLE app.offre (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    titre           VARCHAR(255) NOT NULL,
    description     TEXT NOT NULL,
    lieu            VARCHAR(255) NOT NULL,
    type_contrat    VARCHAR(20) NOT NULL,
    salaire_min     NUMERIC(12, 2),
    salaire_max     NUMERIC(12, 2),
    competences     TEXT[],
    statut          VARCHAR(20) NOT NULL,
    recruteur_id    UUID NOT NULL REFERENCES app.utilisateur (id) ON DELETE RESTRICT,
    publiee_le      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_offre_type_contrat CHECK (
        type_contrat IN ('CDI', 'CDD', 'STAGE', 'ALTERNANCE', 'FREELANCE')
    ),
    CONSTRAINT chk_offre_statut CHECK (
        statut IN ('BROUILLON', 'PUBLIEE', 'CLOTUREE', 'ARCHIVEE')
    )
);

CREATE INDEX idx_offre_recruteur ON app.offre (recruteur_id);
CREATE INDEX idx_offre_statut ON app.offre (statut);

-- ---------------------------------------------------------------------------
-- candidature
-- ---------------------------------------------------------------------------
CREATE TABLE app.candidature (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    offre_id            UUID NOT NULL REFERENCES app.offre (id) ON DELETE RESTRICT,
    candidat_id         UUID NOT NULL REFERENCES app.utilisateur (id) ON DELETE RESTRICT,
    cv_chemin           VARCHAR(512) NOT NULL,
    lettre_texte        TEXT,
    lettre_chemin       VARCHAR(512),
    statut              VARCHAR(20) NOT NULL,
    consentement_rgpd   BOOLEAN NOT NULL,
    consentement_le     TIMESTAMPTZ NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_candidature_offre_candidat UNIQUE (offre_id, candidat_id),
    CONSTRAINT chk_candidature_statut CHECK (
        statut IN ('RECUE', 'EN_COURS', 'ENTRETIEN', 'ACCEPTEE', 'REJETEE', 'RETIREE')
    )
);

CREATE INDEX idx_candidature_offre ON app.candidature (offre_id);
CREATE INDEX idx_candidature_candidat ON app.candidature (candidat_id);
CREATE INDEX idx_candidature_statut ON app.candidature (statut);

-- ---------------------------------------------------------------------------
-- commentaire
-- ---------------------------------------------------------------------------
CREATE TABLE app.commentaire (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    candidature_id          UUID NOT NULL REFERENCES app.candidature (id) ON DELETE CASCADE,
    auteur_id               UUID NOT NULL REFERENCES app.utilisateur (id) ON DELETE RESTRICT,
    statut_candidature      VARCHAR(20) NOT NULL,
    contenu                 TEXT NOT NULL,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_commentaire_statut CHECK (
        statut_candidature IN ('RECUE', 'EN_COURS', 'ENTRETIEN', 'ACCEPTEE', 'REJETEE', 'RETIREE')
    )
);

CREATE INDEX idx_commentaire_candidature ON app.commentaire (candidature_id);
CREATE INDEX idx_commentaire_auteur ON app.commentaire (auteur_id);

-- ---------------------------------------------------------------------------
-- entretien
-- ---------------------------------------------------------------------------
CREATE TABLE app.entretien (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    candidature_id  UUID NOT NULL REFERENCES app.candidature (id) ON DELETE CASCADE,
    organisateur_id UUID NOT NULL REFERENCES app.utilisateur (id) ON DELETE RESTRICT,
    debut           TIMESTAMPTZ NOT NULL,
    duree_minutes   INTEGER NOT NULL,
    lieu            VARCHAR(255),
    lien_visio      VARCHAR(512),
    statut          VARCHAR(20) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_entretien_statut CHECK (
        statut IN ('PLANIFIE', 'MODIFIE', 'ANNULE', 'TERMINE')
    )
);

CREATE INDEX idx_entretien_candidature ON app.entretien (candidature_id);
CREATE INDEX idx_entretien_organisateur ON app.entretien (organisateur_id);
CREATE INDEX idx_entretien_statut ON app.entretien (statut);

-- ---------------------------------------------------------------------------
-- entretien_participant
-- ---------------------------------------------------------------------------
CREATE TABLE app.entretien_participant (
    entretien_id    UUID NOT NULL REFERENCES app.entretien (id) ON DELETE CASCADE,
    utilisateur_id  UUID NOT NULL REFERENCES app.utilisateur (id) ON DELETE RESTRICT,
    PRIMARY KEY (entretien_id, utilisateur_id)
);

CREATE INDEX idx_entretien_participant_utilisateur ON app.entretien_participant (utilisateur_id);

-- ---------------------------------------------------------------------------
-- notification
-- ---------------------------------------------------------------------------
CREATE TABLE app.notification (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    destinataire_id UUID NOT NULL REFERENCES app.utilisateur (id) ON DELETE RESTRICT,
    type            VARCHAR(40) NOT NULL,
    titre           VARCHAR(255) NOT NULL,
    message         TEXT NOT NULL,
    lien            VARCHAR(512),
    lue             BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_notification_type CHECK (
        type IN (
            'CANDIDATURE_RECUE',
            'CANDIDATURE_ACCEPTEE',
            'CANDIDATURE_REFUSEE',
            'ENTRETIEN_PLANIFIE',
            'ENTRETIEN_MODIFIE',
            'TEST_A_PASSER'
        )
    )
);

CREATE INDEX idx_notification_destinataire ON app.notification (destinataire_id);
CREATE INDEX idx_notification_lue ON app.notification (lue);

-- ---------------------------------------------------------------------------
-- analyse_cv
-- ---------------------------------------------------------------------------
CREATE TABLE app.analyse_cv (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    candidature_id  UUID NOT NULL UNIQUE REFERENCES app.candidature (id) ON DELETE CASCADE,
    texte_brut      TEXT,
    competences     JSONB,
    experiences       JSONB,
    formations        JSONB,
    statut          VARCHAR(20) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_analyse_cv_statut CHECK (
        statut IN ('EN_ATTENTE', 'TERMINEE', 'ECHEC')
    )
);

CREATE INDEX idx_analyse_cv_statut ON app.analyse_cv (statut);

-- ---------------------------------------------------------------------------
-- score_correspondance
-- ---------------------------------------------------------------------------
CREATE TABLE app.score_correspondance (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    candidature_id      UUID NOT NULL UNIQUE REFERENCES app.candidature (id) ON DELETE CASCADE,
    score_mots_cles     INTEGER NOT NULL,
    score_ia            INTEGER,
    explication         TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_score_mots_cles CHECK (score_mots_cles BETWEEN 0 AND 100),
    CONSTRAINT chk_score_ia CHECK (score_ia IS NULL OR score_ia BETWEEN 0 AND 100)
);

-- ---------------------------------------------------------------------------
-- dossier_onboarding
-- ---------------------------------------------------------------------------
CREATE TABLE app.dossier_onboarding (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    candidature_id  UUID NOT NULL UNIQUE REFERENCES app.candidature (id) ON DELETE CASCADE,
    employe_id      UUID NOT NULL REFERENCES app.utilisateur (id) ON DELETE RESTRICT,
    mentor_id       UUID REFERENCES app.utilisateur (id) ON DELETE RESTRICT,
    date_arrivee    DATE,
    statut          VARCHAR(20) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_dossier_onboarding_statut CHECK (statut IN ('EN_COURS', 'TERMINE'))
);

CREATE INDEX idx_dossier_onboarding_employe ON app.dossier_onboarding (employe_id);
CREATE INDEX idx_dossier_onboarding_statut ON app.dossier_onboarding (statut);

-- ---------------------------------------------------------------------------
-- document_onboarding
-- ---------------------------------------------------------------------------
CREATE TABLE app.document_onboarding (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dossier_id      UUID NOT NULL REFERENCES app.dossier_onboarding (id) ON DELETE CASCADE,
    libelle         VARCHAR(255) NOT NULL,
    fichier_chemin  VARCHAR(512),
    statut          VARCHAR(20) NOT NULL,
    commentaire_rh  TEXT,
    valide_par_id   UUID REFERENCES app.utilisateur (id) ON DELETE RESTRICT,
    depose_le       TIMESTAMPTZ,
    valide_le       TIMESTAMPTZ,
    CONSTRAINT chk_document_onboarding_statut CHECK (
        statut IN ('A_FOURNIR', 'DEPOSE', 'VALIDE', 'REFUSE')
    )
);

CREATE INDEX idx_document_onboarding_dossier ON app.document_onboarding (dossier_id);
CREATE INDEX idx_document_onboarding_statut ON app.document_onboarding (statut);

-- ---------------------------------------------------------------------------
-- modele_etape_onboarding
-- ---------------------------------------------------------------------------
CREATE TABLE app.modele_etape_onboarding (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    libelle     VARCHAR(255) NOT NULL,
    description TEXT,
    ordre       INTEGER NOT NULL,
    CONSTRAINT chk_modele_etape_ordre CHECK (ordre >= 0)
);

CREATE UNIQUE INDEX uq_modele_etape_ordre ON app.modele_etape_onboarding (ordre);

-- ---------------------------------------------------------------------------
-- etape_onboarding
-- ---------------------------------------------------------------------------
CREATE TABLE app.etape_onboarding (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dossier_id  UUID NOT NULL REFERENCES app.dossier_onboarding (id) ON DELETE CASCADE,
    libelle     VARCHAR(255) NOT NULL,
    description TEXT,
    ordre       INTEGER NOT NULL,
    terminee    BOOLEAN NOT NULL DEFAULT FALSE,
    terminee_le TIMESTAMPTZ,
    CONSTRAINT chk_etape_onboarding_ordre CHECK (ordre >= 0)
);

CREATE INDEX idx_etape_onboarding_dossier ON app.etape_onboarding (dossier_id);

-- ---------------------------------------------------------------------------
-- question
-- ---------------------------------------------------------------------------
CREATE TABLE app.question (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    auteur_id   UUID NOT NULL REFERENCES app.utilisateur (id) ON DELETE RESTRICT,
    type        VARCHAR(20) NOT NULL,
    enonce      TEXT NOT NULL,
    points      INTEGER NOT NULL DEFAULT 1,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_question_type CHECK (type IN ('QCM', 'OUVERTE', 'PERSONNALITE')),
    CONSTRAINT chk_question_points CHECK (points >= 0)
);

CREATE INDEX idx_question_auteur ON app.question (auteur_id);
CREATE INDEX idx_question_type ON app.question (type);

-- ---------------------------------------------------------------------------
-- choix_question
-- ---------------------------------------------------------------------------
CREATE TABLE app.choix_question (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    question_id UUID NOT NULL REFERENCES app.question (id) ON DELETE CASCADE,
    libelle     VARCHAR(512) NOT NULL,
    correct     BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_choix_question_question ON app.choix_question (question_id);

-- ---------------------------------------------------------------------------
-- test (évaluation)
-- ---------------------------------------------------------------------------
CREATE TABLE app.test (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    auteur_id       UUID NOT NULL REFERENCES app.utilisateur (id) ON DELETE RESTRICT,
    titre           VARCHAR(255) NOT NULL,
    description     TEXT,
    duree_minutes   INTEGER NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_test_duree CHECK (duree_minutes > 0)
);

CREATE INDEX idx_test_auteur ON app.test (auteur_id);

-- ---------------------------------------------------------------------------
-- test_question
-- ---------------------------------------------------------------------------
CREATE TABLE app.test_question (
    test_id     UUID NOT NULL REFERENCES app.test (id) ON DELETE CASCADE,
    question_id UUID NOT NULL REFERENCES app.question (id) ON DELETE RESTRICT,
    ordre       INTEGER NOT NULL,
    PRIMARY KEY (test_id, question_id),
    CONSTRAINT chk_test_question_ordre CHECK (ordre >= 0)
);

CREATE INDEX idx_test_question_question ON app.test_question (question_id);

-- ---------------------------------------------------------------------------
-- passage_test
-- ---------------------------------------------------------------------------
CREATE TABLE app.passage_test (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    test_id         UUID NOT NULL REFERENCES app.test (id) ON DELETE RESTRICT,
    candidature_id  UUID NOT NULL REFERENCES app.candidature (id) ON DELETE CASCADE,
    date_limite     TIMESTAMPTZ NOT NULL,
    debut_le        TIMESTAMPTZ,
    fin_le          TIMESTAMPTZ,
    statut          VARCHAR(20) NOT NULL,
    score_auto      INTEGER,
    score_manuel    INTEGER,
    score_total     NUMERIC(6, 2),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_passage_test_statut CHECK (
        statut IN ('ENVOYE', 'EN_COURS', 'TERMINE', 'EXPIRE')
    )
);

CREATE INDEX idx_passage_test_test ON app.passage_test (test_id);
CREATE INDEX idx_passage_test_candidature ON app.passage_test (candidature_id);
CREATE INDEX idx_passage_test_statut ON app.passage_test (statut);

-- ---------------------------------------------------------------------------
-- reponse
-- ---------------------------------------------------------------------------
CREATE TABLE app.reponse (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    passage_id       UUID NOT NULL REFERENCES app.passage_test (id) ON DELETE CASCADE,
    question_id      UUID NOT NULL REFERENCES app.question (id) ON DELETE RESTRICT,
    choix_id         UUID REFERENCES app.choix_question (id) ON DELETE RESTRICT,
    texte            TEXT,
    points_obtenus   NUMERIC(6, 2)
);

CREATE INDEX idx_reponse_passage ON app.reponse (passage_id);
CREATE INDEX idx_reponse_question ON app.reponse (question_id);
CREATE INDEX idx_reponse_choix ON app.reponse (choix_id);