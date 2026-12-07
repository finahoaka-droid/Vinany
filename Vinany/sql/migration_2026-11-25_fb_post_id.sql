-- Migration : clé naturelle fb_post_id (anti-doublons) et date de publication (ordre chronologique).
-- À exécuter une fois : psql -h localhost -p 5433 -U postgres -d facebook -f sql/migration_2026-11-25_fb_post_id.sql

ALTER TABLE donnees_facebook_brutes
    ADD COLUMN IF NOT EXISTS fb_post_id       VARCHAR(64),
    ADD COLUMN IF NOT EXISTS date_publication TIMESTAMP;

ALTER TABLE donnees_facebook_encoded
    ADD COLUMN IF NOT EXISTS fb_post_id       VARCHAR(64),
    ADD COLUMN IF NOT EXISTS date_publication TIMESTAMP;

-- Unicité : plusieurs lignes NULL restent permises (anciennes lignes), mais plus de doublons ensuite.
CREATE UNIQUE INDEX IF NOT EXISTS ux_brutes_fb_post_id  ON donnees_facebook_brutes (fb_post_id);
CREATE UNIQUE INDEX IF NOT EXISTS ux_encoded_fb_post_id ON donnees_facebook_encoded (fb_post_id);

-- Les lignes existantes n'ont ni fb_post_id ni date_publication, et leurs valeurs (zéros silencieux
-- possibles, lien externe défini autrement) datent de l'ancienne logique : le plus propre est de
-- repartir à zéro puis de relancer une collecte complète. Décommenter pour le faire :
-- TRUNCATE donnees_facebook_brutes, donnees_facebook_encoded RESTART IDENTITY;
