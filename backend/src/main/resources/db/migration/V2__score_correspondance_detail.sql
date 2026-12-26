-- M8 : score facultatif, statut du calcul et détail des compétences
ALTER TABLE app.score_correspondance
    ALTER COLUMN score_mots_cles DROP NOT NULL;

ALTER TABLE app.score_correspondance
    ADD COLUMN statut                 VARCHAR(20) NOT NULL DEFAULT 'CALCULE',
    ADD COLUMN competences_trouvees   TEXT[]      NOT NULL DEFAULT '{}',
    ADD COLUMN competences_manquantes TEXT[]      NOT NULL DEFAULT '{}';

ALTER TABLE app.score_correspondance
    ADD CONSTRAINT chk_score_statut
        CHECK (statut IN ('CALCULE', 'SANS_COMPETENCES', 'CV_ILLISIBLE'));

-- Cohérence : un score n'existe que si le calcul a abouti
ALTER TABLE app.score_correspondance
    ADD CONSTRAINT chk_score_present_si_calcule
        CHECK ((statut = 'CALCULE') = (score_mots_cles IS NOT NULL));