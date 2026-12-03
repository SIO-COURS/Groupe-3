-- =============================================================================
--  SPORTEO - Script 1/4 : création de la base (MLR) + données de référence
--  Application mobile Android (espace client / espace vendeur / pilotage)
--  MySQL 8 - InnoDB - utf8mb4
--
--  Ordre d'import : 1 sporteo_mlr1.sql -> 2 comptes.sql -> (codes_vendeur.local.sql)
--                   -> 3 catalogue.sql -> 4 historique_ventes.sql
--  Les références [EF-x-xx] renvoient aux cartes du Trello "Sporteo AP".
-- =============================================================================

DROP DATABASE IF EXISTS sporteo;
CREATE DATABASE sporteo CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE sporteo;

-- -----------------------------------------------------------------------------
--  TABLES DE RÉFÉRENCE
-- -----------------------------------------------------------------------------

-- Rôles : CLIENT, VENDEUR, RESPONSABLE, DIRECTION [EF-T-04]
-- (le "client visiteur" n'a pas de compte : il n'est pas connecté)
CREATE TABLE ROLE (
    ID_ROLE      INT UNSIGNED NOT NULL AUTO_INCREMENT,
    LIBELLE_ROLE VARCHAR(30)  NOT NULL,
    PRIMARY KEY (ID_ROLE),
    UNIQUE KEY UQ_ROLE_LIBELLE (LIBELLE_ROLE)
) ENGINE=InnoDB;

-- Coordonnées affichées au client (« Mon magasin ») ; latitude et longitude servent à trouver
-- le magasin le plus proche de chez lui.
CREATE TABLE MAGASIN (
    ID_MAGASIN         INT UNSIGNED  NOT NULL AUTO_INCREMENT,
    NOM_MAGASIN        VARCHAR(100)  NOT NULL,
    ADRESSE_MAGASIN    VARCHAR(200)  NULL,
    CODEPOSTAL_MAGASIN VARCHAR(10)   NULL,
    VILLE_MAGASIN      VARCHAR(80)   NULL,
    TELEPHONE_MAGASIN  VARCHAR(20)   NULL,
    HORAIRES_MAGASIN   VARCHAR(120)  NULL,
    LATITUDE_MAGASIN   DECIMAL(8,5)  NULL,
    LONGITUDE_MAGASIN  DECIMAL(8,5)  NULL,
    NOTE_MAGASIN       DECIMAL(2,1)  NULL,
    PRIMARY KEY (ID_MAGASIN)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
--  UTILISATEURS [EF-T-03, EF-T-04, EF-C-01, EF-V-01] - sécurité / RGPD
--  Héritage : UTILISATEUR (commun) -> CLIENT / EMPLOYE (spécifique)
-- -----------------------------------------------------------------------------

CREATE TABLE UTILISATEUR (
    ID_UTILISATEUR         INT UNSIGNED  NOT NULL AUTO_INCREMENT,
    ID_ROLE                INT UNSIGNED  NOT NULL,
    EMAIL_UTILISATEUR      VARCHAR(150)  NOT NULL,            -- identifiant de connexion
    MDP_UTILISATEUR        VARCHAR(255)  NOT NULL,            -- hash bcrypt, jamais en clair
    NOM_UTILISATEUR        VARCHAR(80)   NOT NULL,
    PRENOM_UTILISATEUR     VARCHAR(80)   NOT NULL,
    TELEPHONE_UTILISATEUR  VARCHAR(20)   NULL,
    ADRESSE_UTILISATEUR    VARCHAR(200)  NULL,
    CODEPOSTAL_UTILISATEUR VARCHAR(10)   NULL,
    VILLE_UTILISATEUR      VARCHAR(80)   NULL,
    DATE_INSCRIPTION       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSENTEMENT_RGPD      TINYINT(1)    NOT NULL DEFAULT 0,
    DATE_CONSENTEMENT      DATETIME      NULL,
    TOKEN_RESET_MDP        VARCHAR(100)  NULL,                -- mot de passe oublié [EF-C-01]
    EXPIRATION_TOKEN       DATETIME      NULL,
    PRIMARY KEY (ID_UTILISATEUR),
    UNIQUE KEY UQ_UTILISATEUR_EMAIL (EMAIL_UTILISATEUR),
    KEY I_FK_UTILISATEUR_ROLE (ID_ROLE),
    CONSTRAINT FK_UTILISATEUR_ROLE FOREIGN KEY (ID_ROLE) REFERENCES ROLE (ID_ROLE)
) ENGINE=InnoDB;

-- Un client est rattaché à son magasin préféré : c'est là qu'il retire ses commandes,
-- et ce sont les vendeurs de ce magasin qui voient sa fiche.
CREATE TABLE CLIENT (
    ID_UTILISATEUR     INT UNSIGNED NOT NULL,
    ANNIV_CLIENT       DATE         NULL,
    ID_MAGASIN_PREFERE INT UNSIGNED NULL,
    PRIMARY KEY (ID_UTILISATEUR),
    KEY I_FK_CLIENT_MAGASIN (ID_MAGASIN_PREFERE),
    CONSTRAINT FK_CLIENT_UTILISATEUR FOREIGN KEY (ID_UTILISATEUR)
        REFERENCES UTILISATEUR (ID_UTILISATEUR) ON DELETE CASCADE,     -- droit à l'effacement
    CONSTRAINT FK_CLIENT_MAGASIN FOREIGN KEY (ID_MAGASIN_PREFERE)
        REFERENCES MAGASIN (ID_MAGASIN) ON DELETE SET NULL
) ENGINE=InnoDB;

-- Employé = vendeur, responsable ou direction (le rôle est dans UTILISATEUR).
-- ID_MAGASIN est NULL pour la direction (non rattachée à un magasin) : un vendeur n'a accès qu'au sien.
-- CODE_VENDEUR : demandé en plus du mot de passe pour entrer dans l'espace vendeur [EF-V-01].
-- Les codes ne sont jamais dans le dépôt : voir codes_vendeur.local.sql (non versionné).
CREATE TABLE EMPLOYE (
    ID_UTILISATEUR INT UNSIGNED NOT NULL,
    ID_MAGASIN     INT UNSIGNED NULL,
    DATE_CONTRAT   DATE         NULL,
    CODE_VENDEUR   VARCHAR(10)  NULL,
    PRIMARY KEY (ID_UTILISATEUR),
    UNIQUE KEY UQ_EMPLOYE_CODE (CODE_VENDEUR),
    KEY I_FK_EMPLOYE_MAGASIN (ID_MAGASIN),
    CONSTRAINT FK_EMPLOYE_UTILISATEUR FOREIGN KEY (ID_UTILISATEUR)
        REFERENCES UTILISATEUR (ID_UTILISATEUR) ON DELETE CASCADE,
    CONSTRAINT FK_EMPLOYE_MAGASIN FOREIGN KEY (ID_MAGASIN)
        REFERENCES MAGASIN (ID_MAGASIN)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
--  CATALOGUE [EF-T-05, EF-T-06, EF-C-02..05, EF-V-09]
--  UNIVERS (Cyclisme) -> CATEGORIE (Casques) -> SOUS_CATEGORIE (Casques VTT) -> PRODUIT -> VARIANT
-- -----------------------------------------------------------------------------

CREATE TABLE UNIVERS (
    ID_UNIVERS           INT UNSIGNED NOT NULL AUTO_INCREMENT,
    NOM_UNIVERS          VARCHAR(60)  NOT NULL,
    IMAGE_UNIVERS        VARCHAR(500) NULL,      -- adresse de la photo (Wikimedia Commons)
    CREDIT_IMAGE_UNIVERS VARCHAR(255) NULL,      -- auteur et licence de la photo
    PRIMARY KEY (ID_UNIVERS),
    UNIQUE KEY UQ_UNIVERS_NOM (NOM_UNIVERS)
) ENGINE=InnoDB;

CREATE TABLE CATEGORIE (
    ID_CATEGORIE  INT UNSIGNED NOT NULL AUTO_INCREMENT,
    ID_UNIVERS    INT UNSIGNED NOT NULL,
    NOM_CATEGORIE VARCHAR(80)  NOT NULL,
    PRIMARY KEY (ID_CATEGORIE),
    KEY I_FK_CATEGORIE_UNIVERS (ID_UNIVERS),
    CONSTRAINT FK_CATEGORIE_UNIVERS FOREIGN KEY (ID_UNIVERS) REFERENCES UNIVERS (ID_UNIVERS)
) ENGINE=InnoDB;

CREATE TABLE SOUS_CATEGORIE (
    ID_SOUS_CATEGORIE  INT UNSIGNED NOT NULL AUTO_INCREMENT,
    ID_CATEGORIE       INT UNSIGNED NOT NULL,
    NOM_SOUS_CATEGORIE VARCHAR(80)  NOT NULL,
    PRIMARY KEY (ID_SOUS_CATEGORIE),
    KEY I_FK_SOUS_CATEGORIE_CATEGORIE (ID_CATEGORIE),
    CONSTRAINT FK_SOUS_CATEGORIE_CATEGORIE FOREIGN KEY (ID_CATEGORIE) REFERENCES CATEGORIE (ID_CATEGORIE)
) ENGINE=InnoDB;

-- Marque : nécessaire pour le filtre par marque [EF-C-04]
CREATE TABLE MARQUE (
    ID_MARQUE  INT UNSIGNED NOT NULL AUTO_INCREMENT,
    NOM_MARQUE VARCHAR(60)  NOT NULL,
    PRIMARY KEY (ID_MARQUE),
    UNIQUE KEY UQ_MARQUE_NOM (NOM_MARQUE)
) ENGINE=InnoDB;

-- Prix : on enregistre le prix de vente HORS TAXES et le taux de TVA ; le prix TTC payé par le
-- client en est déduit par MySQL (colonne calculée) : il ne peut jamais être en désaccord avec eux.
CREATE TABLE PRODUIT (
    ID_PRODUIT        INT UNSIGNED  NOT NULL AUTO_INCREMENT,
    ID_SOUS_CATEGORIE INT UNSIGNED  NOT NULL,
    ID_MARQUE         INT UNSIGNED  NULL,
    NOM_PRODUIT       VARCHAR(120)  NOT NULL,
    DESC_PRODUIT      TEXT          NULL,
    PUBLIC_PRODUIT    ENUM('Homme','Femme','Enfant','Mixte') NOT NULL DEFAULT 'Mixte',
    PRIX_VENTE_HT     DECIMAL(10,4) NOT NULL,   -- 4 décimales : le TTC retombe toujours juste (159,99 €)
    TAUX_TVA          DECIMAL(4,2)  NOT NULL DEFAULT 20.00,
    PRIX_VENTE_TTC    DECIMAL(10,2) AS (ROUND(PRIX_VENTE_HT * (1 + TAUX_TVA / 100), 2)) STORED,
    PRIX_ACHAT_HT     DECIMAL(10,2) NOT NULL,   -- sert au calcul de la marge [EF-D-05]
    IMAGE_PRODUIT     VARCHAR(500)  NULL,       -- adresse de la photo
    CREDIT_IMAGE      VARCHAR(255)  NULL,       -- crédit de la photo officielle (© marque · site d'origine)
    DATE_AJOUT        DATE          NOT NULL DEFAULT (CURRENT_DATE),
    ACTIF_PRODUIT     TINYINT(1)    NOT NULL DEFAULT 1,
                      -- 0 = retiré du catalogue. On ne supprime pas un produit déjà vendu
                      -- (LIGNE_COMMANDE y fait référence) [EF-V-09]
    PRIMARY KEY (ID_PRODUIT),
    KEY I_FK_PRODUIT_SOUS_CATEGORIE (ID_SOUS_CATEGORIE),
    KEY I_FK_PRODUIT_MARQUE (ID_MARQUE),
    KEY I_PRODUIT_PRIX (PRIX_VENTE_TTC),
    CONSTRAINT CK_PRODUIT_PRIX CHECK (PRIX_VENTE_HT >= 0 AND PRIX_ACHAT_HT >= 0),
    CONSTRAINT CK_PRODUIT_TVA CHECK (TAUX_TVA BETWEEN 0 AND 100),
    CONSTRAINT FK_PRODUIT_SOUS_CATEGORIE FOREIGN KEY (ID_SOUS_CATEGORIE)
        REFERENCES SOUS_CATEGORIE (ID_SOUS_CATEGORIE),
    CONSTRAINT FK_PRODUIT_MARQUE FOREIGN KEY (ID_MARQUE) REFERENCES MARQUE (ID_MARQUE)
) ENGINE=InnoDB;

CREATE TABLE VARIANT (
    ID_VARIANT INT UNSIGNED NOT NULL AUTO_INCREMENT,
    ID_PRODUIT INT UNSIGNED NOT NULL,
    TAILLE     VARCHAR(20)  NOT NULL,
    COULEUR    VARCHAR(40)  NOT NULL,
    PRIMARY KEY (ID_VARIANT),
    UNIQUE KEY UQ_VARIANT (ID_PRODUIT, TAILLE, COULEUR),
    CONSTRAINT FK_VARIANT_PRODUIT FOREIGN KEY (ID_PRODUIT) REFERENCES PRODUIT (ID_PRODUIT)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
--  STOCK PAR MAGASIN ET PAR VARIANTE [EF-T-02, EF-T-06, EF-C-06, EF-V-02..04]
--  QUANTITE est UNSIGNED : MySQL refuse une quantité négative (zéro survente).
--  Disponibilité = QUANTITE > 0 : on ne la stocke nulle part ailleurs.
--  Produit "en tension" = QUANTITE <= SEUIL_ALERTE [EF-V-04, EF-D-07]
-- -----------------------------------------------------------------------------

CREATE TABLE STOCK (
    ID_MAGASIN   INT UNSIGNED NOT NULL,
    ID_VARIANT   INT UNSIGNED NOT NULL,
    QUANTITE     INT UNSIGNED NOT NULL DEFAULT 0,
    SEUIL_ALERTE INT UNSIGNED NOT NULL DEFAULT 3,
    PRIMARY KEY (ID_MAGASIN, ID_VARIANT),
    KEY I_FK_STOCK_VARIANT (ID_VARIANT),
    CONSTRAINT FK_STOCK_MAGASIN FOREIGN KEY (ID_MAGASIN) REFERENCES MAGASIN (ID_MAGASIN),
    CONSTRAINT FK_STOCK_VARIANT FOREIGN KEY (ID_VARIANT) REFERENCES VARIANT (ID_VARIANT)
) ENGINE=InnoDB;

-- Historique des mouvements de stock [EF-V-03]
-- QUANTITE_MOUVEMENT est signée : +5 pour un réassort, -1 pour une vente...
-- La somme des mouvements d'une ligne de stock redonne sa quantité actuelle.
CREATE TABLE MOUVEMENT_STOCK (
    ID_MOUVEMENT       INT UNSIGNED NOT NULL AUTO_INCREMENT,
    ID_MAGASIN         INT UNSIGNED NOT NULL,
    ID_VARIANT         INT UNSIGNED NOT NULL,
    ID_EMPLOYE         INT UNSIGNED NULL,          -- NULL = mouvement automatique (vente en ligne)
    TYPE_MOUVEMENT     ENUM('REASSORT','INVENTAIRE','AJUSTEMENT','VENTE','ANNULATION') NOT NULL,
    QUANTITE_MOUVEMENT INT          NOT NULL,
    DATE_MOUVEMENT     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    COMMENTAIRE        VARCHAR(255) NULL,
    PRIMARY KEY (ID_MOUVEMENT),
    KEY I_FK_MOUVEMENT_STOCK (ID_MAGASIN, ID_VARIANT),
    KEY I_FK_MOUVEMENT_EMPLOYE (ID_EMPLOYE),
    CONSTRAINT FK_MOUVEMENT_STOCK FOREIGN KEY (ID_MAGASIN, ID_VARIANT)
        REFERENCES STOCK (ID_MAGASIN, ID_VARIANT),
    CONSTRAINT FK_MOUVEMENT_EMPLOYE FOREIGN KEY (ID_EMPLOYE)
        REFERENCES EMPLOYE (ID_UTILISATEUR) ON DELETE SET NULL
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
--  PANIER [EF-C-08] - réservé aux clients connectés
-- -----------------------------------------------------------------------------

CREATE TABLE LIGNE_PANIER (
    ID_UTILISATEUR INT UNSIGNED NOT NULL,     -- le client
    ID_VARIANT     INT UNSIGNED NOT NULL,
    QUANTITE       INT UNSIGNED NOT NULL DEFAULT 1,
    PRIMARY KEY (ID_UTILISATEUR, ID_VARIANT),
    KEY I_FK_PANIER_VARIANT (ID_VARIANT),
    CONSTRAINT FK_PANIER_CLIENT FOREIGN KEY (ID_UTILISATEUR)
        REFERENCES CLIENT (ID_UTILISATEUR) ON DELETE CASCADE,
    CONSTRAINT FK_PANIER_VARIANT FOREIGN KEY (ID_VARIANT) REFERENCES VARIANT (ID_VARIANT)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
--  COMMANDES [EF-C-09..11, EF-V-05..08, tableaux de bord EF-D-*]
--  ID_CLIENT   : NULL = client de passage sans compte (vente en magasin)
--  ID_VENDEUR  : NULL = commande passée en ligne par le client
--  ID_MAGASIN  : magasin dont le stock est décrémenté
--  CA (hors taxes) = somme(QUANTITE * PRIX_UNITAIRE_HT) des commandes PAYEE, PREPAREE ou TERMINEE
-- -----------------------------------------------------------------------------

CREATE TABLE COMMANDE (
    ID_COMMANDE   INT UNSIGNED NOT NULL AUTO_INCREMENT,
    ID_CLIENT     INT UNSIGNED NULL,
    ID_VENDEUR    INT UNSIGNED NULL,
    ID_MAGASIN    INT UNSIGNED NOT NULL,
    DATE_COMMANDE DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    STATUT        ENUM('EN_ATTENTE','PAYEE','PREPAREE','TERMINEE','ANNULEE') NOT NULL DEFAULT 'EN_ATTENTE',
    MODE_PAIEMENT ENUM('CB','ESPECES') NULL,                -- paiement simulé
    PRIMARY KEY (ID_COMMANDE),
    KEY I_FK_COMMANDE_CLIENT (ID_CLIENT),
    KEY I_FK_COMMANDE_VENDEUR (ID_VENDEUR),
    KEY I_FK_COMMANDE_MAGASIN (ID_MAGASIN),
    KEY I_COMMANDE_DATE (DATE_COMMANDE),
    CONSTRAINT FK_COMMANDE_CLIENT FOREIGN KEY (ID_CLIENT)
        REFERENCES CLIENT (ID_UTILISATEUR) ON DELETE SET NULL,  -- on garde la vente, on anonymise
    CONSTRAINT FK_COMMANDE_VENDEUR FOREIGN KEY (ID_VENDEUR)
        REFERENCES EMPLOYE (ID_UTILISATEUR) ON DELETE SET NULL,
    CONSTRAINT FK_COMMANDE_MAGASIN FOREIGN KEY (ID_MAGASIN) REFERENCES MAGASIN (ID_MAGASIN)
) ENGINE=InnoDB;

-- Prix figés au moment de la vente : un changement de prix ou de TVA ne modifie pas les anciennes ventes.
CREATE TABLE LIGNE_COMMANDE (
    ID_COMMANDE         INT UNSIGNED  NOT NULL,
    ID_VARIANT          INT UNSIGNED  NOT NULL,
    QUANTITE            INT UNSIGNED  NOT NULL,
    PRIX_UNITAIRE_HT    DECIMAL(10,4) NOT NULL,
    TAUX_TVA            DECIMAL(4,2)  NOT NULL,
    PRIX_UNITAIRE_TTC   DECIMAL(10,2) AS (ROUND(PRIX_UNITAIRE_HT * (1 + TAUX_TVA / 100), 2)) STORED,
    PRIX_ACHAT_UNITAIRE DECIMAL(10,2) NOT NULL,   -- coût HT au moment de la vente (marge exacte) [EF-D-05]
    PRIMARY KEY (ID_COMMANDE, ID_VARIANT),
    KEY I_FK_LIGNE_VARIANT (ID_VARIANT),
    CONSTRAINT FK_LIGNE_COMMANDE FOREIGN KEY (ID_COMMANDE)
        REFERENCES COMMANDE (ID_COMMANDE) ON DELETE CASCADE,
    CONSTRAINT FK_LIGNE_VARIANT FOREIGN KEY (ID_VARIANT) REFERENCES VARIANT (ID_VARIANT)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
--  AVIS ET FAVORIS [EF-C-12, EF-C-13 - priorité "Souhaité"]
--  PSEUDO_AVIS (« Emma L. ») est gardé avec l'avis : si le client supprime son compte,
--  l'avis reste mais n'est plus relié à personne (ON DELETE SET NULL).
-- -----------------------------------------------------------------------------

CREATE TABLE AVIS (
    ID_AVIS          INT UNSIGNED NOT NULL AUTO_INCREMENT,
    ID_PRODUIT       INT UNSIGNED NOT NULL,
    ID_UTILISATEUR   INT UNSIGNED NULL,
    PSEUDO_AVIS      VARCHAR(40)  NOT NULL,
    NOTE_AVIS        TINYINT UNSIGNED NOT NULL,
    COMMENTAIRE_AVIS TEXT         NULL,
    DATE_AVIS        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (ID_AVIS),
    UNIQUE KEY UQ_AVIS_CLIENT_PRODUIT (ID_UTILISATEUR, ID_PRODUIT),   -- un avis par produit
    KEY I_FK_AVIS_PRODUIT (ID_PRODUIT),
    CONSTRAINT CK_AVIS_NOTE CHECK (NOTE_AVIS BETWEEN 1 AND 5),
    CONSTRAINT FK_AVIS_PRODUIT FOREIGN KEY (ID_PRODUIT) REFERENCES PRODUIT (ID_PRODUIT),
    CONSTRAINT FK_AVIS_CLIENT FOREIGN KEY (ID_UTILISATEUR)
        REFERENCES CLIENT (ID_UTILISATEUR) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE FAVORI (
    ID_UTILISATEUR INT UNSIGNED NOT NULL,
    ID_PRODUIT     INT UNSIGNED NOT NULL,
    DATE_AJOUT     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (ID_UTILISATEUR, ID_PRODUIT),
    KEY I_FK_FAVORI_PRODUIT (ID_PRODUIT),
    CONSTRAINT FK_FAVORI_CLIENT FOREIGN KEY (ID_UTILISATEUR)
        REFERENCES CLIENT (ID_UTILISATEUR) ON DELETE CASCADE,
    CONSTRAINT FK_FAVORI_PRODUIT FOREIGN KEY (ID_PRODUIT) REFERENCES PRODUIT (ID_PRODUIT)
) ENGINE=InnoDB;


-- =============================================================================
--  DONNÉES DE RÉFÉRENCE
-- =============================================================================

INSERT INTO ROLE (ID_ROLE, LIBELLE_ROLE) VALUES
 (1, 'CLIENT'), (2, 'VENDEUR'), (3, 'RESPONSABLE'), (4, 'DIRECTION');

-- Numéros en 01 99 00 et 04 65 71 : plages réservées par l'ARCEP aux œuvres de fiction.
INSERT INTO MAGASIN (ID_MAGASIN, NOM_MAGASIN, ADRESSE_MAGASIN, CODEPOSTAL_MAGASIN, VILLE_MAGASIN,
                     TELEPHONE_MAGASIN, HORAIRES_MAGASIN, LATITUDE_MAGASIN, LONGITUDE_MAGASIN, NOTE_MAGASIN) VALUES
 (1, 'Sporteo Paris Centre', '52 rue de Rivoli', '75004', 'Paris', '01 99 00 12 34',
     'Lun-Sam 9h30-20h · Dim 10h-19h', 48.85810, 2.35120, 4.5),
 (2, 'Sporteo Lyon Part-Dieu', '17 rue du Docteur Bouchut', '69003', 'Lyon', '04 65 71 23 45',
     'Lun-Sam 9h30-19h30 · Dim fermé', 45.76060, 4.85900, 4.2);


-- =============================================================================
--  COMPTE MYSQL UTILISÉ PAR L'APPLICATION ANDROID
--  L'app ne se connecte jamais en root : ce compte n'a accès qu'à la base sporteo
--  et ne peut ni créer ni supprimer de tables.
--  mysql_native_password : compatible avec le driver JDBC 5.1 utilisé sur Android.
-- =============================================================================

CREATE USER IF NOT EXISTS 'sporteo_app'@'%' IDENTIFIED WITH mysql_native_password BY 'Sporteo2026!';
GRANT SELECT, INSERT, UPDATE, DELETE ON sporteo.* TO 'sporteo_app'@'%';
FLUSH PRIVILEGES;
