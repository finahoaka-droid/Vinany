CREATE DATABASE vinany;

CREATE TABLE donnees_facebook_brutes (
    id                        SERIAL PRIMARY KEY,
    longueur_message          INTEGER,
    nb_hashtags               INTEGER,
    nb_tags                   INTEGER,
    contient_lien_externe     BOOLEAN,
    contient_emoji            BOOLEAN,
    contient_question         BOOLEAN,
    type_post                 TEXT,
    ratio_image               TEXT,
    nb_photos_album           INTEGER,
    duree_video               DOUBLE PRECISION,
    longueur_titre_video      INTEGER,
    jour_semaine              TEXT,
    heure_publication         INTEGER,
    jours_depuis_dernier_post INTEGER,
    nb_posts_7j               INTEGER,
    nb_posts_30j              INTEGER,
    vues                      DOUBLE PRECISION,
    reactions                 DOUBLE PRECISION,
    commentaires              INTEGER,
    date_insertion            TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fb_post_id                VARCHAR(64),
    date_publication          TIMESTAMP,
    message                   TEXT,
    reel                      BOOLEAN,
    vues_sponsorisees         DOUBLE PRECISION,
    CONSTRAINT ux_brutes_fb_post_id UNIQUE (fb_post_id)
);

CREATE TABLE donnees_facebook_encoded (
    id                        SERIAL PRIMARY KEY,
    longueur_message          DOUBLE PRECISION,
    nb_hashtags               DOUBLE PRECISION,
    nb_tags                   DOUBLE PRECISION,
    contient_lien_externe     DOUBLE PRECISION,
    contient_emoji            DOUBLE PRECISION,
    contient_question         DOUBLE PRECISION,
    type_post_photo           DOUBLE PRECISION,
    type_post_album           DOUBLE PRECISION,
    type_post_video           DOUBLE PRECISION,
    type_post_lien            DOUBLE PRECISION,
    type_post_evenement       DOUBLE PRECISION,
    ratio_image               DOUBLE PRECISION,
    nb_photos_album           DOUBLE PRECISION,
    duree_video               DOUBLE PRECISION,
    longueur_titre_video      DOUBLE PRECISION,
    jour_lundi                DOUBLE PRECISION,
    jour_mardi                DOUBLE PRECISION,
    jour_mercredi             DOUBLE PRECISION,
    jour_jeudi                DOUBLE PRECISION,
    jour_vendredi             DOUBLE PRECISION,
    jour_samedi               DOUBLE PRECISION,
    heure_publication         DOUBLE PRECISION,
    jours_depuis_dernier_post DOUBLE PRECISION,
    nb_posts_7j               DOUBLE PRECISION,
    nb_posts_30j              DOUBLE PRECISION,
    vues                      DOUBLE PRECISION,
    reactions                 DOUBLE PRECISION,
    commentaires              DOUBLE PRECISION,
    date_insertion            TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    reactions_classe          VARCHAR(50),
    commentaires_classe       VARCHAR(50),
    vues_classe               VARCHAR(50),
    fb_post_id                VARCHAR(64),
    date_publication          TIMESTAMP,
    reel                      DOUBLE PRECISION,
    sans_texte                DOUBLE PRECISION,
    nb_emojis                 DOUBLE PRECISION,
    nb_sauts_ligne            DOUBLE PRECISION,
    nb_exclamations           DOUBLE PRECISION,
    part_majuscules           DOUBLE PRECISION,
    nb_chiffres               DOUBLE PRECISION,
    sponsorisee               DOUBLE PRECISION,
    CONSTRAINT ux_encoded_fb_post_id UNIQUE (fb_post_id)
);

CREATE TABLE modeles_classification_facebook (
    id                SERIAL PRIMARY KEY,
    nom_modele        VARCHAR(255),
    variable_cible    VARCHAR(100),
    accuracy          DOUBLE PRECISION,
    date_entrainement TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    modele_binaire    BYTEA,
    moment_heures     INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE configuration_facebook (
    id                INTEGER      PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    page_id           VARCHAR(64)  NOT NULL,
    nom_page          VARCHAR(255),
    access_token      TEXT         NOT NULL,
    date_modification TIMESTAMP    NOT NULL DEFAULT now()
);

-- Une mesure inconnue reste NULL, jamais 0.
CREATE TABLE mesures_publication (
    id           SERIAL PRIMARY KEY,
    fb_post_id   VARCHAR(64) NOT NULL,
    age_heures   INTEGER     NOT NULL,
    commentaires INTEGER,
    reactions    DOUBLE PRECISION,
    vues         DOUBLE PRECISION,
    date_mesure  TIMESTAMP   NOT NULL,
    CONSTRAINT uq_mesures_publication UNIQUE (fb_post_id, age_heures)
);

CREATE TABLE publications_suivies (
    fb_post_id       VARCHAR(64) PRIMARY KEY,
    date_publication TIMESTAMP   NOT NULL,
    type_post        VARCHAR(50),
    message          TEXT,
    date_ajout       TIMESTAMP   NOT NULL
);

-- Une estimation n'est jamais recalculée : elle est comparée ensuite au résultat réel.
CREATE TABLE estimations_publication (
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
