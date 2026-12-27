-- Migration 02 : exécutions, fichiers produits, journal de reprise et liens vers les pages.
-- À exécuter après 01 : psql -h localhost -U postgres -d vinany -v ON_ERROR_STOP=1 -f sql/02_executions_et_liens.sql
--
-- Les colonnes ajoutées aux tables existantes sont facultatives. Les anciennes unicités restent en place :
-- l'application actuelle continue de lire et d'écrire. Peut être rejouée sans effet.

BEGIN;

-- ------------------------------------------------------------------ tables de référence

CREATE TABLE IF NOT EXISTS type_execution (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);
INSERT INTO type_execution (code, libelle, ordre) VALUES
    ('COLLECTE',     'Collecte',              1),
    ('ENTRAINEMENT', 'Entraînement',          2),
    ('REPRISE',      'Reprise de l''existant', 3)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS etat_execution (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);
INSERT INTO etat_execution (code, libelle, ordre) VALUES
    ('EN_ATTENTE', 'En attente', 1),
    ('EN_COURS',   'En cours',   2),
    ('TERMINE',    'Terminé',    3),
    ('PARTIEL',    'Partiel',    4),
    ('ERREUR',     'Erreur',     5)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS etape_execution (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);
INSERT INTO etape_execution (code, libelle, ordre) VALUES
    ('RECUPERATION_POSTS',   'Récupération des publications', 1),
    ('TRAITEMENT_POSTS',     'Traitement des publications',   2),
    ('ENCODAGE',             'Encodage',                      3),
    ('SAUVEGARDE',           'Sauvegarde',                    4),
    ('GENERATION_CSV',       'Génération des fichiers CSV',   5),
    ('ENTRAINEMENT_MODELES', 'Entraînement des modèles',      6)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS cible (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);
INSERT INTO cible (code, libelle, ordre) VALUES
    ('reactions_classe',    'Réactions',    1),
    ('commentaires_classe', 'Commentaires', 2),
    ('vues_classe',         'Vues',         3)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS algorithme (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);
INSERT INTO algorithme (code, libelle, ordre) VALUES
    ('J48_CONTRAINT', 'J48 contraint', 1),
    ('RANDOM_FOREST', 'Random Forest', 2)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS verdict (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);
INSERT INTO verdict (code, libelle, ordre) VALUES
    ('FIABLE',      'Fiable',               1),
    ('NON_FIABLE',  'Non fiable',           2),
    ('INSUFFISANT', 'Données insuffisantes', 3)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS compatibilite_modele (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);
INSERT INTO compatibilite_modele (code, libelle, ordre) VALUES
    ('COMPATIBLE',   'Compatible',   1),
    ('INCOMPATIBLE', 'Incompatible', 2),
    ('NON_VERIFIE',  'Non vérifié',  3)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS type_artefact (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);
INSERT INTO type_artefact (code, libelle, ordre) VALUES
    ('TRACE_BRUTE',      'Trace brute',        1),
    ('TRACE_ENCODEE',    'Trace encodée',      2),
    ('JEU_ENTRAINEMENT', 'Jeu d''entraînement', 3),
    ('RAPPORT',          'Rapport',            4)
ON CONFLICT (code) DO NOTHING;

-- ------------------------------------------------------------------ exécutions et fichiers

CREATE TABLE IF NOT EXISTS execution (
    id                      UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    rattachement_id         UUID         NOT NULL REFERENCES rattachement_page (id),
    type_code               VARCHAR(100) NOT NULL REFERENCES type_execution (code),
    etat_code               VARCHAR(100) NOT NULL REFERENCES etat_execution (code),
    etape_code              VARCHAR(100) REFERENCES etape_execution (code),
    parametres              JSONB,
    date_creation           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    date_debut              TIMESTAMPTZ,
    date_fin                TIMESTAMPTZ,
    date_battement          TIMESTAMPTZ,
    progression_actuelle    INTEGER,
    progression_totale      INTEGER,
    resultat                JSONB,
    cle_idempotence         VARCHAR(100),
    version_encodeur        VARCHAR(50),
    empreinte_donnees       VARCHAR(64),
    CONSTRAINT ux_execution_rattachement_id UNIQUE (rattachement_id, id),
    CONSTRAINT ux_execution_idempotence UNIQUE (rattachement_id, cle_idempotence)
);

-- Une seule tâche active par page rattachée.
CREATE UNIQUE INDEX IF NOT EXISTS ux_execution_active
    ON execution (rattachement_id) WHERE etat_code IN ('EN_ATTENTE', 'EN_COURS');

CREATE TABLE IF NOT EXISTS artefact_execution (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    execution_id    UUID         NOT NULL REFERENCES execution (id),
    type_code       VARCHAR(100) NOT NULL REFERENCES type_artefact (code),
    chemin_relatif  TEXT         NOT NULL,
    taille_octets   BIGINT,
    empreinte       VARCHAR(64),
    date_creation   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ux_artefact_chemin UNIQUE (execution_id, chemin_relatif)
);

-- Bilan de chaque reprise : initial = repris + isole.
CREATE TABLE IF NOT EXISTS journal_reprise (
    id              BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    date_reprise    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    rattachement_id UUID,
    element         VARCHAR(100) NOT NULL,
    nb_initial      INTEGER      NOT NULL,
    nb_repris       INTEGER      NOT NULL,
    nb_isole        INTEGER      NOT NULL,
    motif           TEXT,
    CONSTRAINT ck_journal_reprise_total CHECK (nb_initial = nb_repris + nb_isole)
);

-- ------------------------------------------------------------------ liens facultatifs

ALTER TABLE donnees_facebook_brutes
    ADD COLUMN IF NOT EXISTS rattachement_id       UUID REFERENCES rattachement_page (id),
    ADD COLUMN IF NOT EXISTS derniere_collecte_id  UUID;

ALTER TABLE donnees_facebook_encoded
    ADD COLUMN IF NOT EXISTS rattachement_id UUID REFERENCES rattachement_page (id);

ALTER TABLE modeles_classification_facebook
    ADD COLUMN IF NOT EXISTS rattachement_id    UUID REFERENCES rattachement_page (id),
    ADD COLUMN IF NOT EXISTS execution_id       UUID,
    ADD COLUMN IF NOT EXISTS algorithme_code    VARCHAR(100) REFERENCES algorithme (code),
    ADD COLUMN IF NOT EXISTS verdict_code       VARCHAR(100) REFERENCES verdict (code),
    ADD COLUMN IF NOT EXISTS compatibilite_code VARCHAR(100) NOT NULL DEFAULT 'NON_VERIFIE'
        REFERENCES compatibilite_modele (code),
    ADD COLUMN IF NOT EXISTS nb_publications    INTEGER,
    ADD COLUMN IF NOT EXISTS seuils             JSONB,
    ADD COLUMN IF NOT EXISTS rapport            JSONB,
    ADD COLUMN IF NOT EXISTS empreinte_schema   VARCHAR(64),
    ADD COLUMN IF NOT EXISTS format_modele      VARCHAR(50);

CREATE UNIQUE INDEX IF NOT EXISTS ux_brutes_rattachement_post
    ON donnees_facebook_brutes (rattachement_id, fb_post_id);
CREATE UNIQUE INDEX IF NOT EXISTS ux_encoded_rattachement_post
    ON donnees_facebook_encoded (rattachement_id, fb_post_id);
CREATE UNIQUE INDEX IF NOT EXISTS ux_modeles_execution_cible
    ON modeles_classification_facebook (execution_id, variable_cible);

CREATE INDEX IF NOT EXISTS ix_brutes_rattachement_date
    ON donnees_facebook_brutes (rattachement_id, date_publication, id);
CREATE INDEX IF NOT EXISTS ix_encoded_rattachement_date
    ON donnees_facebook_encoded (rattachement_id, date_publication, id);
CREATE INDEX IF NOT EXISTS ix_modeles_rattachement_cible_date
    ON modeles_classification_facebook (rattachement_id, variable_cible, date_entrainement DESC, id DESC);

COMMIT;
