-- Migration : premières heures des publications, estimations à 3 h et 24 h, suivi.
-- À exécuter une fois, après migration_2026-12-28_texte_reel_sponsorisee.sql :
--   psql -h localhost -p 5433 -U postgres -d vinany -f sql/migration_2026-12-28_premieres_heures.sql
-- Les modèles existants gardent le moment 0 (avant publication) et restent utilisés comme avant.

BEGIN;

ALTER TABLE modeles_classification_facebook
    ADD COLUMN IF NOT EXISTS moment_heures INTEGER NOT NULL DEFAULT 0;

-- Une mesure inconnue reste NULL, jamais 0.
CREATE TABLE IF NOT EXISTS mesures_publication (
    id           SERIAL PRIMARY KEY,
    fb_post_id   VARCHAR(64) NOT NULL,
    age_heures   INTEGER     NOT NULL,
    commentaires INTEGER,
    reactions    DOUBLE PRECISION,
    vues         DOUBLE PRECISION,
    date_mesure  TIMESTAMP   NOT NULL,
    CONSTRAINT uq_mesures_publication UNIQUE (fb_post_id, age_heures)
);

CREATE TABLE IF NOT EXISTS publications_suivies (
    fb_post_id       VARCHAR(64) PRIMARY KEY,
    date_publication TIMESTAMP   NOT NULL,
    type_post        VARCHAR(50),
    message          TEXT,
    date_ajout       TIMESTAMP   NOT NULL
);

-- Une estimation n'est jamais recalculée : elle est comparée ensuite au résultat réel.
CREATE TABLE IF NOT EXISTS estimations_publication (
    id              SERIAL PRIMARY KEY,
    fb_post_id      VARCHAR(64)      NOT NULL REFERENCES publications_suivies (fb_post_id) ON DELETE CASCADE,
    moment_heures   INTEGER          NOT NULL,
    variable_cible  VARCHAR(100)     NOT NULL,
    classe          VARCHAR(50)      NOT NULL,
    tranche         VARCHAR(100),
    probabilite     DOUBLE PRECISION NOT NULL,
    fiabilite       VARCHAR(30),
    seuil_bas       BIGINT           NOT NULL,
    seuil_haut      BIGINT,
    modele_id       INTEGER,
    date_estimation TIMESTAMP        NOT NULL,
    CONSTRAINT uq_estimations_publication UNIQUE (fb_post_id, moment_heures, variable_cible)
);

COMMIT;
