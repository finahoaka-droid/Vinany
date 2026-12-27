-- Migration 01 : comptes, pages rattachées, accès Facebook et préférences de colonnes.
-- À exécuter depuis Vinany/ : psql -h localhost -U postgres -d vinany -v ON_ERROR_STOP=1 -f sql/01_comptes_et_pages.sql
--
-- N'ajoute que de nouvelles tables. L'application actuelle continue de fonctionner.
-- Peut être rejouée sans effet. Nécessite PostgreSQL 13 ou plus (gen_random_uuid).

BEGIN;

-- ------------------------------------------------------------------ tables de référence

CREATE TABLE IF NOT EXISTS statut_utilisateur (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);
INSERT INTO statut_utilisateur (code, libelle, ordre) VALUES
    ('ACTIF',     'Actif',     1),
    ('DESACTIVE', 'Désactivé', 2)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS type_rattachement (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);
INSERT INTO type_rattachement (code, libelle, ordre) VALUES
    ('NON_ENREGISTREE', 'Non enregistrée', 1),
    ('ENREGISTREE',     'Enregistrée',     2)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS etat_acces (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);
INSERT INTO etat_acces (code, libelle, ordre) VALUES
    ('VALIDE',         'Valide',             1),
    ('PARTIEL',        'Diagnostic partiel', 2),
    ('EXPIRE',         'Expiré',             3),
    ('REVOQUE',        'Révoqué',            4),
    ('DROIT_MANQUANT', 'Droit manquant',     5)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS permission_meta (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);
INSERT INTO permission_meta (code, libelle, ordre) VALUES
    ('pages_show_list',         'Liste des pages',             1),
    ('pages_read_engagement',   'Lecture des publications',    2),
    ('pages_read_user_content', 'Lecture des commentaires',    3),
    ('read_insights',           'Lecture des statistiques',    4)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS entite_affichable (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);
INSERT INTO entite_affichable (code, libelle, ordre) VALUES
    ('donneesfacebookbrute',         'Données brutes',   1),
    ('donneesfacebookencoded',       'Données encodées', 2),
    ('modelesclassificationfacebook', 'Modèles',         3)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS type_vue (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);
INSERT INTO type_vue (code, libelle, ordre) VALUES
    ('list',   'Liste', 1),
    ('detail', 'Fiche', 2)
ON CONFLICT (code) DO NOTHING;

-- ------------------------------------------------------------------ comptes et pages

-- identifiant : valeur déjà normalisée par l'application (sans espaces autour, en minuscules).
-- empreinte_mot_de_passe : absente tant que le mot de passe n'a pas été défini. La connexion est alors refusée.
CREATE TABLE IF NOT EXISTS utilisateur (
    id                        UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    identifiant               VARCHAR(100) NOT NULL,
    empreinte_mot_de_passe    TEXT,
    statut_code               VARCHAR(100) NOT NULL REFERENCES statut_utilisateur (code),
    version_securite          INTEGER      NOT NULL DEFAULT 1,
    mot_de_passe_a_changer    BOOLEAN      NOT NULL DEFAULT FALSE,
    date_creation             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    date_derniere_connexion   TIMESTAMPTZ,
    CONSTRAINT ux_utilisateur_identifiant UNIQUE (identifiant),
    CONSTRAINT ck_utilisateur_identifiant CHECK (identifiant <> '' AND identifiant = lower(btrim(identifiant)))
);

CREATE TABLE IF NOT EXISTS rattachement_page (
    id                        UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    utilisateur_id            UUID         NOT NULL REFERENCES utilisateur (id),
    fb_page_id                VARCHAR(64)  NOT NULL,
    nom_officiel              VARCHAR(255),
    alias                     VARCHAR(255),
    type_code                 VARCHAR(100) NOT NULL REFERENCES type_rattachement (code),
    date_creation             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    date_derniere_utilisation TIMESTAMPTZ,
    version_modification      INTEGER      NOT NULL DEFAULT 0,
    CONSTRAINT ux_rattachement_utilisateur_page UNIQUE (utilisateur_id, fb_page_id)
);

-- Une ligne par page enregistrée. Le jeton n'y est jamais écrit en clair.
CREATE TABLE IF NOT EXISTS acces_facebook (
    rattachement_id   UUID         PRIMARY KEY REFERENCES rattachement_page (id),
    jeton_chiffre     BYTEA        NOT NULL,
    nonce             BYTEA        NOT NULL,
    version_cle       VARCHAR(50)  NOT NULL,
    application_meta  VARCHAR(64),
    date_emission     TIMESTAMPTZ,
    date_expiration   TIMESTAMPTZ,
    date_controle     TIMESTAMPTZ,
    etat_code         VARCHAR(100) NOT NULL REFERENCES etat_acces (code),
    code_erreur       VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS acces_permission (
    rattachement_id UUID         NOT NULL REFERENCES acces_facebook (rattachement_id),
    permission_code VARCHAR(100) NOT NULL REFERENCES permission_meta (code),
    PRIMARY KEY (rattachement_id, permission_code)
);

CREATE TABLE IF NOT EXISTS preference_colonnes (
    utilisateur_id    UUID         NOT NULL REFERENCES utilisateur (id),
    entite_code       VARCHAR(100) NOT NULL REFERENCES entite_affichable (code),
    vue_code          VARCHAR(100) NOT NULL REFERENCES type_vue (code),
    colonnes          JSONB        NOT NULL,
    date_modification TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (utilisateur_id, entite_code, vue_code)
);

COMMIT;
