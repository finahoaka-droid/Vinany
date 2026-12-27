-- Migration 03 : rattache les données existantes au compte et à la page désignés.
-- À exécuter après 01 et 02, sans collecte ni entraînement en cours :
--   psql -h localhost -U postgres -d vinany -v identifiant=<compte> -v rapports="$(cat rapports.json)" \
--        -f sql/03_reprise_controlee.sql
--
-- identifiant : compte destinataire. S'il n'existe pas, il est créé désactivé et sans mot de passe.
-- rapports    : facultatif, sortie de sql/outils/ExtraireRapports.java. Sans lui, les modèles sont
--               rattachés avec la compatibilité NON_VERIFIE.
--
-- La page vient de configuration_facebook. Son jeton n'est ni copié ni affiché. Le chiffrement relève
-- d'une commande Spring, donc la page reste NON_ENREGISTREE jusque-là.
-- Aucune ligne n'est supprimée. Une ligne d'une autre page ou sans fb_post_id reste sans rattachement,
-- avec son motif dans journal_reprise. Le script peut être rejoué pour reprendre des lignes ajoutées depuis.

\set ON_ERROR_STOP on
\if :{?identifiant}
\else
  DO $$ BEGIN RAISE EXCEPTION 'Paramètre manquant : -v identifiant=<compte>'; END $$;
\endif
\if :{?rapports}
\else
  \set rapports '[]'
\endif

BEGIN;

LOCK TABLE donnees_facebook_brutes, donnees_facebook_encoded, modeles_classification_facebook
    IN SHARE ROW EXCLUSIVE MODE;

CREATE TEMP TABLE p ON COMMIT DROP AS
SELECT lower(btrim(:'identifiant')) AS identifiant,
       :'rapports'::jsonb           AS rapports,
       NULL::uuid                   AS rattachement_id;

DO $$
BEGIN
    IF (SELECT count(*) FROM configuration_facebook) <> 1 THEN
        RAISE EXCEPTION 'Aucune page configurée : reprise impossible.';
    END IF;
    IF EXISTS (SELECT 1 FROM execution WHERE etat_code IN ('EN_ATTENTE', 'EN_COURS')) THEN
        RAISE EXCEPTION 'Une exécution est en cours : reprise refusée.';
    END IF;
END $$;

-- ------------------------------------------------------------------ compte et page

INSERT INTO utilisateur (identifiant, statut_code, mot_de_passe_a_changer)
SELECT identifiant, 'DESACTIVE', TRUE FROM p
ON CONFLICT (identifiant) DO NOTHING;

INSERT INTO rattachement_page (utilisateur_id, fb_page_id, nom_officiel, type_code, date_derniere_utilisation)
SELECT u.id, c.page_id, c.nom_page, 'NON_ENREGISTREE', now()
FROM p JOIN utilisateur u USING (identifiant) CROSS JOIN configuration_facebook c
ON CONFLICT (utilisateur_id, fb_page_id) DO NOTHING;

UPDATE p SET rattachement_id = r.id
FROM utilisateur u, rattachement_page r, configuration_facebook c
WHERE u.identifiant = p.identifiant AND r.utilisateur_id = u.id AND r.fb_page_id = c.page_id;

-- ------------------------------------------------------------------ publications

-- Seules les paires brute et encodée de la page sont reprises.
CREATE TEMP TABLE paires ON COMMIT DROP AS
SELECT b.id AS brute_id, e.id AS encoded_id, b.date_insertion
FROM donnees_facebook_brutes b
JOIN donnees_facebook_encoded e USING (fb_post_id)
CROSS JOIN configuration_facebook c
WHERE b.rattachement_id IS NULL AND e.rattachement_id IS NULL
  AND starts_with(b.fb_post_id, c.page_id || '_')
  AND b.date_publication IS NOT DISTINCT FROM e.date_publication;

INSERT INTO journal_reprise (rattachement_id, element, nb_initial, nb_repris, nb_isole, motif)
SELECT p.rattachement_id, t.element, t.n, x.n, t.n - x.n,
       CASE WHEN t.n > x.n THEN 'Sans fb_post_id, sans paire concordante ou d''une autre page' END
FROM p, (SELECT count(*)::int AS n FROM paires) x,
     (SELECT 'donnees_facebook_brutes' AS element, count(*)::int AS n
      FROM donnees_facebook_brutes WHERE rattachement_id IS NULL
      UNION ALL
      SELECT 'donnees_facebook_encoded', count(*)::int
      FROM donnees_facebook_encoded WHERE rattachement_id IS NULL) t
WHERE t.n > 0;

WITH nouvelle AS (
    INSERT INTO execution (rattachement_id, type_code, etat_code, date_debut, date_fin, parametres, resultat)
    SELECT p.rattachement_id, 'REPRISE', 'TERMINE', min(x.date_insertion), max(x.date_insertion),
           '{"objet": "publications"}', jsonb_build_object('nbPublications', count(*))
    FROM p, paires x GROUP BY p.rattachement_id
    RETURNING id, rattachement_id
)
UPDATE donnees_facebook_brutes b
SET rattachement_id = n.rattachement_id, derniere_collecte_id = n.id
FROM nouvelle n, paires x WHERE b.id = x.brute_id;

UPDATE donnees_facebook_encoded e SET rattachement_id = p.rattachement_id
FROM p, paires x WHERE e.id = x.encoded_id;

-- ------------------------------------------------------------------ modèles

-- Un rapport n'est retenu que si son empreinte est celle du binaire en base.
-- Une seule exécution si chaque cible a au plus un modèle à reprendre. Sinon une par modèle,
-- car rien ne prouve alors lesquels ont été entraînés ensemble.
CREATE TEMP TABLE modeles ON COMMIT DROP AS
SELECT m.id, m.date_entrainement, r.v AS fiche, gen_random_uuid() AS execution_id
FROM modeles_classification_facebook m
JOIN cible c ON c.code = m.variable_cible
CROSS JOIN p
LEFT JOIN LATERAL (
    SELECT v FROM jsonb_array_elements(p.rapports) v
    WHERE (v ->> 'id')::int = m.id AND v ->> 'empreinte' = encode(sha256(m.modele_binaire), 'hex')
) r ON TRUE
WHERE m.rattachement_id IS NULL AND m.modele_binaire IS NOT NULL;

UPDATE modeles SET execution_id = (SELECT execution_id FROM modeles ORDER BY id LIMIT 1)
WHERE NOT EXISTS (
    SELECT 1 FROM modeles x JOIN modeles_classification_facebook m USING (id)
    GROUP BY m.variable_cible HAVING count(*) > 1);

INSERT INTO journal_reprise (rattachement_id, element, nb_initial, nb_repris, nb_isole, motif)
SELECT p.rattachement_id, 'modeles_classification_facebook', t.n, x.n, t.n - x.n,
       CASE WHEN t.n > x.n THEN 'Cible inconnue ou binaire absent' END
FROM p, (SELECT count(*)::int AS n FROM modeles) x,
     (SELECT count(*)::int AS n FROM modeles_classification_facebook WHERE rattachement_id IS NULL) t
WHERE t.n > 0;

INSERT INTO execution (id, rattachement_id, type_code, etat_code, date_debut, date_fin, parametres, resultat)
SELECT m.execution_id, p.rattachement_id, 'REPRISE', 'TERMINE', min(m.date_entrainement), max(m.date_entrainement),
       '{"objet": "modeles"}', jsonb_build_object('nbModeles', count(*))
FROM p, modeles m GROUP BY m.execution_id, p.rattachement_id;

UPDATE modeles_classification_facebook m
SET rattachement_id    = p.rattachement_id,
    execution_id       = x.execution_id,
    algorithme_code    = a.code,
    verdict_code       = x.fiche ->> 'verdict',
    compatibilite_code = CASE WHEN x.fiche IS NULL THEN 'NON_VERIFIE' ELSE 'COMPATIBLE' END,
    nb_publications    = (x.fiche ->> 'nbPublications')::int,
    seuils             = x.fiche -> 'seuils',
    rapport            = x.fiche -> 'rapport',
    empreinte_schema   = x.fiche ->> 'empreinteSchema',
    format_modele      = x.fiche ->> 'format'
FROM p, modeles x LEFT JOIN algorithme a ON a.libelle = x.fiche ->> 'algorithme'
WHERE m.id = x.id;

-- ------------------------------------------------------------------ bilan

SELECT element, nb_initial, nb_repris, nb_isole, motif
FROM journal_reprise WHERE date_reprise = now() ORDER BY id;

COMMIT;
