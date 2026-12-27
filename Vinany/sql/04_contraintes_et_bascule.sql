-- Migration 04 : rend les rattachements obligatoires et retire le stockage global.
-- À exécuter après 03 : psql -h localhost -U postgres -d vinany -v ON_ERROR_STOP=1 -f sql/04_contraintes_et_bascule.sql
--
-- NE PAS EXÉCUTER avec l'application actuelle : elle écrit sans rattachement et lit configuration_facebook.
-- À réserver à la version qui gère les comptes et les pages, après sauvegarde et rejeu de 03.
-- Le script s'arrête sans rien modifier si une ligne n'est pas rattachée ou si le jeton n'est pas repris.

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

    SELECT count(*) INTO n
    FROM configuration_facebook c
    WHERE NOT EXISTS (
        SELECT 1 FROM rattachement_page r JOIN acces_facebook a ON a.rattachement_id = r.id
        WHERE r.fb_page_id = c.page_id AND r.type_code = 'ENREGISTREE');
    IF n > 0 THEN
        RAISE EXCEPTION 'Le jeton de configuration_facebook n''a pas encore été chiffré dans acces_facebook.';
    END IF;
END $$;

ALTER TABLE donnees_facebook_brutes
    ALTER COLUMN rattachement_id SET NOT NULL,
    ALTER COLUMN fb_post_id SET NOT NULL,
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
    ADD CONSTRAINT fk_modeles_cible FOREIGN KEY (variable_cible) REFERENCES cible (code),
    ADD CONSTRAINT fk_modeles_execution
        FOREIGN KEY (rattachement_id, execution_id) REFERENCES execution (rattachement_id, id);

-- Une ancienne installation porte ces unicités sous forme d'index et non de contrainte.
DROP INDEX IF EXISTS ux_brutes_fb_post_id;
DROP INDEX IF EXISTS ux_encoded_fb_post_id;

DROP TABLE configuration_facebook;

COMMIT;
