-- Migration 05 : conserve la date à laquelle Meta arrête l'accès aux données d'un jeton.
-- Un jeton de page sans échéance a tout de même cette limite.
-- Base existante et installation neuve : après 04.
--   psql -h localhost -U postgres -d vinany -v ON_ERROR_STOP=1 -f sql/05_fin_acces_donnees.sql
--
-- À exécuter avant de démarrer la version qui affiche le diagnostic des jetons. Peut être rejouée.
-- Aucune ligne existante n'est modifiée.

BEGIN;

ALTER TABLE acces_facebook
    ADD COLUMN IF NOT EXISTS date_fin_donnees TIMESTAMPTZ;

COMMIT;
