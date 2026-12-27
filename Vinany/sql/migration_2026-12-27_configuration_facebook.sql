-- Migration : configuration de la page Facebook et du token depuis l'interface.
-- À exécuter une fois : psql -h localhost -p 5433 -U postgres -d facebook -f sql/migration_2026-12-27_configuration_facebook.sql
--
-- La table ne contient qu'une seule ligne (id = 1) : la page analysée et son token.
-- Le token n'est jamais renvoyé en entier par l'API, seulement un aperçu masqué.

CREATE TABLE IF NOT EXISTS configuration_facebook (
    id                INTEGER      PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    page_id           VARCHAR(64)  NOT NULL,
    nom_page          VARCHAR(255),
    access_token      TEXT         NOT NULL,
    date_modification TIMESTAMP    NOT NULL DEFAULT now()
);
