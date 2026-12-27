-- Migration 04 : rend les rattachements obligatoires et remplace les unicités globales par des unicités par page.
-- Base existante : après 03. Installation neuve : après 02.
--   psql -h localhost -U postgres -d vinany -v ON_ERROR_STOP=1 -f sql/04_contraintes_et_bascule.sql
--
-- À exécuter avec la version qui gère les données par page, API arrêtée et sauvegarde faite.
-- Sans ce script, deux comptes ne peuvent pas collecter la même page Facebook.
-- Il s'arrête sans rien modifier si une ligne n'est pas rattachée. Il peut être rejoué.
-- configuration_facebook n'est pas touchée : son jeton en clair disparaît lors de l'enregistrement d'un jeton
-- pour cette page, ou avec la commande --reprendre-jeton.

BEGIN;

LOCK TABLE donnees_facebook_brutes, donnees_facebook_encoded, modeles_classification_facebook
    IN ACCESS EXCLUSIVE MODE;

DO $$
DECLARE
    n INTEGER;
BEGIN
    SELECT (SELECT count(*) FROM donnees_facebook_brutes WHERE rattachement_id IS NULL OR fb_post_id IS NULL)
         + (SELECT count(*) FROM donnees_facebook_encoded WHERE rattachement_id IS NULL OR fb_post_id IS NULL)
         + (SELECT count(*) FROM modeles_classification_facebook WHERE rattachement_id IS NULL OR execution_id IS NULL)
    INTO n;
    IF n > 0 THEN
        RAISE EXCEPTION '% ligne(s) sans rattachement : rejouer 03 ou traiter les exceptions du journal.', n;
    END IF;
END $$;

ALTER TABLE donnees_facebook_encoded
    DROP CONSTRAINT IF EXISTS fk_encoded_brute;

ALTER TABLE donnees_facebook_brutes
    ALTER COLUMN rattachement_id SET NOT NULL,
    ALTER COLUMN fb_post_id SET NOT NULL,
    DROP CONSTRAINT IF EXISTS fk_brutes_derniere_collecte,
    ADD CONSTRAINT fk_brutes_derniere_collecte
        FOREIGN KEY (rattachement_id, derniere_collecte_id) REFERENCES execution (rattachement_id, id),
    DROP CONSTRAINT IF EXISTS ux_brutes_fb_post_id;

ALTER TABLE donnees_facebook_encoded
    ALTER COLUMN rattachement_id SET NOT NULL,
    ALTER COLUMN fb_post_id SET NOT NULL,
    ADD CONSTRAINT fk_encoded_brute
        FOREIGN KEY (rattachement_id, fb_post_id) REFERENCES donnees_facebook_brutes (rattachement_id, fb_post_id),
    DROP CONSTRAINT IF EXISTS ux_encoded_fb_post_id;

ALTER TABLE modeles_classification_facebook
    ALTER COLUMN rattachement_id SET NOT NULL,
    ALTER COLUMN execution_id SET NOT NULL,
    ALTER COLUMN variable_cible SET NOT NULL,
    DROP CONSTRAINT IF EXISTS fk_modeles_cible,
    ADD CONSTRAINT fk_modeles_cible FOREIGN KEY (variable_cible) REFERENCES cible (code),
    DROP CONSTRAINT IF EXISTS fk_modeles_execution,
    ADD CONSTRAINT fk_modeles_execution
        FOREIGN KEY (rattachement_id, execution_id) REFERENCES execution (rattachement_id, id);

-- Une ancienne installation porte ces unicités sous forme d'index et non de contrainte.
DROP INDEX IF EXISTS ux_brutes_fb_post_id;
DROP INDEX IF EXISTS ux_encoded_fb_post_id;

COMMIT;
