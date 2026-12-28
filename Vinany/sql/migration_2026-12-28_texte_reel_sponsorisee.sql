-- Migration : texte, reel et vues sponsorisées des publications, et variables qui en découlent.
-- À exécuter une fois, avant de démarrer la nouvelle version :
--   psql -h localhost -p 5433 -U postgres -d vinany -f sql/migration_2026-12-28_texte_reel_sponsorisee.sql
-- Les lignes existantes gardent des valeurs NULL (inconnues) jusqu'à la prochaine collecte de leur période.

BEGIN;

ALTER TABLE donnees_facebook_brutes
    ADD COLUMN IF NOT EXISTS message           TEXT,
    ADD COLUMN IF NOT EXISTS reel              BOOLEAN,
    ADD COLUMN IF NOT EXISTS vues_sponsorisees DOUBLE PRECISION;

ALTER TABLE donnees_facebook_encoded
    ADD COLUMN IF NOT EXISTS reel            DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS sans_texte      DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS nb_emojis       DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS nb_sauts_ligne  DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS nb_exclamations DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS part_majuscules DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS nb_chiffres     DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS sponsorisee     DOUBLE PRECISION;

COMMIT;
