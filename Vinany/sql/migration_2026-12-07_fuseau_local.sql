-- Migration : jour et heure de publication en heure locale (Madagascar, UTC+3) au lieu de l'UTC.
-- À exécuter une fois : psql -h localhost -p 5433 -U postgres -d facebook -f sql/migration_2026-12-07_fuseau_local.sql
--
-- Les nouvelles collectes calculent déjà l'heure locale (propriété app.collecte.fuseau-horaire).
-- Cette migration corrige les lignes existantes à partir de date_publication (stockée en UTC) :
-- elle est rejouable sans danger, car elle repart toujours de date_publication.
--
-- Limites :
--  * les lignes sans date_publication (anciennes collectes) ne sont pas touchées ;
--  * jours_depuis_dernier_post, nb_posts_7j et nb_posts_30j ne sont pas recalculés (ils dépendent de la fenêtre
--    de collecte) : pour les avoir exacts, relancer une collecte complète.
-- Après la migration, relancer l'entraînement (POST /entrainement/lancer) : les modèles déjà stockés ont appris
-- sur des heures en UTC.

BEGIN;

UPDATE donnees_facebook_brutes
SET heure_publication = EXTRACT(HOUR FROM (date_publication AT TIME ZONE 'UTC' AT TIME ZONE 'Indian/Antananarivo'))::int,
    jour_semaine = CASE EXTRACT(ISODOW FROM (date_publication AT TIME ZONE 'UTC' AT TIME ZONE 'Indian/Antananarivo'))::int
        WHEN 1 THEN 'lundi'
        WHEN 2 THEN 'mardi'
        WHEN 3 THEN 'mercredi'
        WHEN 4 THEN 'jeudi'
        WHEN 5 THEN 'vendredi'
        WHEN 6 THEN 'samedi'
        ELSE 'dimanche'
    END
WHERE date_publication IS NOT NULL;

-- Jours encodés en one-hot ; dimanche est la modalité de référence (tout à 0).
UPDATE donnees_facebook_encoded
SET heure_publication = EXTRACT(HOUR FROM (date_publication AT TIME ZONE 'UTC' AT TIME ZONE 'Indian/Antananarivo')),
    jour_lundi    = (EXTRACT(ISODOW FROM (date_publication AT TIME ZONE 'UTC' AT TIME ZONE 'Indian/Antananarivo')) = 1)::int,
    jour_mardi    = (EXTRACT(ISODOW FROM (date_publication AT TIME ZONE 'UTC' AT TIME ZONE 'Indian/Antananarivo')) = 2)::int,
    jour_mercredi = (EXTRACT(ISODOW FROM (date_publication AT TIME ZONE 'UTC' AT TIME ZONE 'Indian/Antananarivo')) = 3)::int,
    jour_jeudi    = (EXTRACT(ISODOW FROM (date_publication AT TIME ZONE 'UTC' AT TIME ZONE 'Indian/Antananarivo')) = 4)::int,
    jour_vendredi = (EXTRACT(ISODOW FROM (date_publication AT TIME ZONE 'UTC' AT TIME ZONE 'Indian/Antananarivo')) = 5)::int,
    jour_samedi   = (EXTRACT(ISODOW FROM (date_publication AT TIME ZONE 'UTC' AT TIME ZONE 'Indian/Antananarivo')) = 6)::int
WHERE date_publication IS NOT NULL;

COMMIT;
