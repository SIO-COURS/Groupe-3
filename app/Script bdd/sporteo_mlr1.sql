-- =============================================================================
--  SPORTEO - Script de création de la base (MLR corrigé) + jeu de test
--  Application mobile Android (espace client / espace vendeur / pilotage)
--  MySQL 8 (WAMP) - InnoDB - utf8mb4
--
--  Mot de passe de tous les comptes de test : "password" (hash bcrypt)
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

CREATE TABLE MAGASIN (
    ID_MAGASIN           INT UNSIGNED  NOT NULL AUTO_INCREMENT,
    NOM_MAGASIN          VARCHAR(100)  NOT NULL,
    LOCALISATION_MAGASIN VARCHAR(150)  NULL,
    NOTE_MAGASIN         DECIMAL(2,1)  NULL,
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
    ADRESSE_UTILISATEUR    VARCHAR(200)  NULL,
    CODEPOSTAL_UTILISATEUR VARCHAR(10)   NULL,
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

CREATE TABLE CLIENT (
    ID_UTILISATEUR INT UNSIGNED NOT NULL,
    ANNIV_CLIENT   DATE         NULL,
    PRIMARY KEY (ID_UTILISATEUR),
    CONSTRAINT FK_CLIENT_UTILISATEUR FOREIGN KEY (ID_UTILISATEUR)
        REFERENCES UTILISATEUR (ID_UTILISATEUR) ON DELETE CASCADE      -- droit à l'effacement
) ENGINE=InnoDB;

-- Employé = vendeur, responsable ou direction (le rôle est dans UTILISATEUR).
-- ID_MAGASIN est NULL pour la direction (non rattachée à un magasin).
CREATE TABLE EMPLOYE (
    ID_UTILISATEUR INT UNSIGNED NOT NULL,
    ID_MAGASIN     INT UNSIGNED NULL,
    DATE_CONTRAT   DATE         NULL,
    PRIMARY KEY (ID_UTILISATEUR),
    KEY I_FK_EMPLOYE_MAGASIN (ID_MAGASIN),
    CONSTRAINT FK_EMPLOYE_UTILISATEUR FOREIGN KEY (ID_UTILISATEUR)
        REFERENCES UTILISATEUR (ID_UTILISATEUR) ON DELETE CASCADE,
    CONSTRAINT FK_EMPLOYE_MAGASIN FOREIGN KEY (ID_MAGASIN)
        REFERENCES MAGASIN (ID_MAGASIN)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
--  CATALOGUE [EF-T-05, EF-T-06, EF-C-02..05, EF-V-09]
--  UNIVERS (Running, Fitness...) -> CATEGORIE -> PRODUIT -> VARIANT (taille/couleur)
-- -----------------------------------------------------------------------------

CREATE TABLE UNIVERS (
    ID_UNIVERS  INT UNSIGNED NOT NULL AUTO_INCREMENT,
    NOM_UNIVERS VARCHAR(60)  NOT NULL,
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

-- Marque : nécessaire pour le filtre par marque [EF-C-04]
CREATE TABLE MARQUE (
    ID_MARQUE  INT UNSIGNED NOT NULL AUTO_INCREMENT,
    NOM_MARQUE VARCHAR(60)  NOT NULL,
    PRIMARY KEY (ID_MARQUE),
    UNIQUE KEY UQ_MARQUE_NOM (NOM_MARQUE)
) ENGINE=InnoDB;

CREATE TABLE PRODUIT (
    ID_PRODUIT          INT UNSIGNED  NOT NULL AUTO_INCREMENT,
    ID_CATEGORIE        INT UNSIGNED  NOT NULL,
    ID_MARQUE           INT UNSIGNED  NULL,
    NOM_PRODUIT         VARCHAR(120)  NOT NULL,
    DESC_PRODUIT        TEXT          NULL,
    PRIX_VENTE_PRODUIT  DECIMAL(10,2) NOT NULL,
    PRIX_ACHAT_PRODUIT  DECIMAL(10,2) NOT NULL,   -- sert au calcul de la marge [EF-D-05]
    IMAGE_PRODUIT       VARCHAR(255)  NULL,       -- URL ou nom de fichier de l'image
    ACTIF_PRODUIT       TINYINT(1)    NOT NULL DEFAULT 1,
                        -- 0 = retiré du catalogue. On ne supprime pas un produit déjà vendu
                        -- (LIGNE_COMMANDE y fait référence) [EF-V-09]
    PRIMARY KEY (ID_PRODUIT),
    KEY I_FK_PRODUIT_CATEGORIE (ID_CATEGORIE),
    KEY I_FK_PRODUIT_MARQUE (ID_MARQUE),
    CONSTRAINT FK_PRODUIT_CATEGORIE FOREIGN KEY (ID_CATEGORIE) REFERENCES CATEGORIE (ID_CATEGORIE),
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
--  CA = somme(QUANTITE * PRIX_UNITAIRE) des commandes PAYEE, PREPAREE ou TERMINEE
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

CREATE TABLE LIGNE_COMMANDE (
    ID_COMMANDE         INT UNSIGNED  NOT NULL,
    ID_VARIANT          INT UNSIGNED  NOT NULL,
    QUANTITE            INT UNSIGNED  NOT NULL,
    PRIX_UNITAIRE       DECIMAL(10,2) NOT NULL,   -- prix de vente au moment de la vente
    PRIX_ACHAT_UNITAIRE DECIMAL(10,2) NOT NULL,   -- coût au moment de la vente (marge exacte) [EF-D-05]
    PRIMARY KEY (ID_COMMANDE, ID_VARIANT),
    KEY I_FK_LIGNE_VARIANT (ID_VARIANT),
    CONSTRAINT FK_LIGNE_COMMANDE FOREIGN KEY (ID_COMMANDE)
        REFERENCES COMMANDE (ID_COMMANDE) ON DELETE CASCADE,
    CONSTRAINT FK_LIGNE_VARIANT FOREIGN KEY (ID_VARIANT) REFERENCES VARIANT (ID_VARIANT)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
--  AVIS ET FAVORIS [EF-C-12, EF-C-13 - priorité "Souhaité"]
-- -----------------------------------------------------------------------------

CREATE TABLE AVIS (
    ID_AVIS          INT UNSIGNED NOT NULL AUTO_INCREMENT,
    ID_PRODUIT       INT UNSIGNED NOT NULL,
    ID_UTILISATEUR   INT UNSIGNED NOT NULL,
    NOTE_AVIS        TINYINT UNSIGNED NOT NULL,
    COMMENTAIRE_AVIS TEXT         NULL,
    DATE_AVIS        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (ID_AVIS),
    UNIQUE KEY UQ_AVIS_CLIENT_PRODUIT (ID_UTILISATEUR, ID_PRODUIT),   -- un avis par produit
    KEY I_FK_AVIS_PRODUIT (ID_PRODUIT),
    CONSTRAINT CK_AVIS_NOTE CHECK (NOTE_AVIS BETWEEN 1 AND 5),
    CONSTRAINT FK_AVIS_PRODUIT FOREIGN KEY (ID_PRODUIT) REFERENCES PRODUIT (ID_PRODUIT),
    CONSTRAINT FK_AVIS_CLIENT FOREIGN KEY (ID_UTILISATEUR)
        REFERENCES CLIENT (ID_UTILISATEUR) ON DELETE CASCADE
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
--  JEU DE DONNÉES DE TEST
-- =============================================================================

INSERT INTO ROLE (ID_ROLE, LIBELLE_ROLE) VALUES
 (1, 'CLIENT'), (2, 'VENDEUR'), (3, 'RESPONSABLE'), (4, 'DIRECTION');

INSERT INTO MAGASIN (ID_MAGASIN, NOM_MAGASIN, LOCALISATION_MAGASIN, NOTE_MAGASIN) VALUES
 (1, 'Sporteo Paris Centre', 'Paris (75)', 4.5),
 (2, 'Sporteo Lyon Part-Dieu', 'Lyon (69)', 4.2);

-- Mot de passe de tous les comptes : "password" (hash bcrypt)
INSERT INTO UTILISATEUR
 (ID_UTILISATEUR, ID_ROLE, EMAIL_UTILISATEUR, MDP_UTILISATEUR, NOM_UTILISATEUR, PRENOM_UTILISATEUR,
  ADRESSE_UTILISATEUR, CODEPOSTAL_UTILISATEUR, CONSENTEMENT_RGPD, DATE_CONSENTEMENT) VALUES
 (1, 4, 'claire.martin@sporteo.test', '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Martin',  'Claire', '12 rue du Siège',      '75001', 1, NOW()),
 (2, 3, 'paul.durand@sporteo.test',   '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Durand',  'Paul',   '5 rue de Rivoli',      '75004', 1, NOW()),
 (3, 2, 'sophie.bernard@sporteo.test','$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Bernard', 'Sophie', '8 avenue Victoria',    '75001', 1, NOW()),
 (4, 2, 'lucas.petit@sporteo.test',   '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Petit',   'Lucas',  '3 rue Garibaldi',      '69003', 1, NOW()),
 (5, 1, 'emma.leroy@example.com',     '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Leroy',   'Emma',   '21 rue des Lilas',     '75020', 1, NOW()),
 (6, 1, 'hugo.moreau@example.com',    '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Moreau',  'Hugo',   '14 cours Lafayette',   '69003', 1, NOW()),
 (7, 1, 'lea.simon@example.com',      '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Simon',   'Léa',    '9 boulevard Voltaire', '75011', 1, NOW());

INSERT INTO CLIENT (ID_UTILISATEUR, ANNIV_CLIENT) VALUES
 (5, '1998-03-14'), (6, '1995-11-02'), (7, '2001-07-21');

INSERT INTO EMPLOYE (ID_UTILISATEUR, ID_MAGASIN, DATE_CONTRAT) VALUES
 (1, NULL, '2018-01-15'),
 (2, 1,    '2020-09-01'),
 (3, 1,    '2023-02-06'),
 (4, 2,    '2024-04-15');

-- Les 7 univers demandés par EF-T-05
INSERT INTO UNIVERS (ID_UNIVERS, NOM_UNIVERS) VALUES
 (1, 'Running'), (2, 'Fitness'), (3, 'Cyclisme'), (4, 'Randonnée'),
 (5, 'Natation'), (6, 'Sports collectifs'), (7, 'Sports de raquette');

INSERT INTO CATEGORIE (ID_CATEGORIE, ID_UNIVERS, NOM_CATEGORIE) VALUES
 (1, 1, 'Chaussures de running'),
 (2, 1, 'Textile running'),
 (3, 2, 'Haltères et poids'),
 (4, 3, 'Casques'),
 (5, 4, 'Chaussures de randonnée'),
 (6, 5, 'Maillots de bain'),
 (7, 6, 'Ballons'),
 (8, 7, 'Raquettes');

INSERT INTO MARQUE (ID_MARQUE, NOM_MARQUE) VALUES
 (1, 'Nike'), (2, 'Adidas'), (3, 'Asics'), (4, 'Salomon'), (5, 'Arena'), (6, 'Babolat');

INSERT INTO PRODUIT (ID_PRODUIT, ID_CATEGORIE, ID_MARQUE, NOM_PRODUIT, DESC_PRODUIT, PRIX_VENTE_PRODUIT, PRIX_ACHAT_PRODUIT, ACTIF_PRODUIT) VALUES
 (1, 1, 1, 'Chaussures Road Pro',        'Chaussures de running route, amorti réactif.',      129.90, 65.00, 1),
 (2, 1, 3, 'Chaussures Run Light',       'Chaussures légères pour sorties rapides.',           99.90, 50.00, 1),
 (3, 2, 2, 'T-shirt Respirant',          'T-shirt technique séchage rapide.',                  29.90, 10.00, 1),
 (4, 3, 2, 'Haltères réglables 10 kg',   'Paire d''haltères réglables pour la musculation.',   39.90, 20.00, 1),
 (5, 4, 1, 'Casque Vélo Aero',           'Casque aérodynamique ventilé.',                      59.90, 25.00, 1),
 (6, 5, 4, 'Chaussures Rando Alpine',    'Chaussures de randonnée imperméables.',             149.90, 75.00, 1),
 (7, 6, 5, 'Maillot Natation Pro',       'Maillot de bain résistant au chlore.',               34.90, 14.00, 1),
 (8, 7, 2, 'Ballon de football T5',      'Ballon cousu main, taille officielle.',              24.90,  9.00, 1),
 (9, 8, 6, 'Raquette Pure Drive',        'Raquette de tennis polyvalente 300 g.',             179.90, 95.00, 1),
 (10, 2, 1, 'Coupe-vent Running 2024',   'Ancienne collection, retirée du catalogue.',         49.90, 20.00, 0);

INSERT INTO VARIANT (ID_VARIANT, ID_PRODUIT, TAILLE, COULEUR) VALUES
 (1, 1, '42', 'Noir'),   (2, 1, '43', 'Noir'),   (3, 1, '43', 'Blanc'),
 (4, 2, '41', 'Bleu'),   (5, 2, '42', 'Bleu'),
 (6, 3, 'M',  'Blanc'),  (7, 3, 'L',  'Blanc'),  (8, 3, 'M',  'Noir'),
 (9, 4, 'Unique', 'Noir'),
 (10, 5, 'M', 'Rouge'),  (11, 5, 'L', 'Rouge'),
 (12, 6, '42', 'Gris'),  (13, 6, '43', 'Gris'),
 (14, 7, '38', 'Noir'),  (15, 7, '40', 'Bleu'),
 (16, 8, '5', 'Blanc'),
 (17, 9, 'G2', 'Bleu'),  (18, 9, 'G3', 'Bleu'),
 (19, 10, 'M', 'Jaune');

-- Stock Paris : variantes 3, 8, 11, 15 en tension (quantité <= seuil), variante 5 en rupture
-- Stock Lyon  : variante 18 en rupture
INSERT INTO STOCK (ID_MAGASIN, ID_VARIANT, QUANTITE, SEUIL_ALERTE) VALUES
 (1, 1, 8, 3),  (1, 2, 5, 3),  (1, 3, 2, 3),  (1, 4, 6, 3),  (1, 5, 0, 3),
 (1, 6, 12, 5), (1, 7, 9, 5),  (1, 8, 4, 5),  (1, 9, 15, 5),
 (1, 10, 7, 3), (1, 11, 3, 3), (1, 12, 5, 2), (1, 13, 4, 2),
 (1, 14, 6, 2), (1, 15, 1, 2), (1, 16, 20, 5), (1, 17, 3, 1),
 (2, 1, 4, 3),  (2, 2, 6, 3),  (2, 6, 10, 5), (2, 7, 7, 5),  (2, 9, 8, 5),  (2, 12, 3, 2),
 (2, 14, 5, 2), (2, 16, 12, 5), (2, 17, 2, 1), (2, 18, 0, 1);

INSERT INTO MOUVEMENT_STOCK (ID_MAGASIN, ID_VARIANT, ID_EMPLOYE, TYPE_MOUVEMENT, QUANTITE_MOUVEMENT, DATE_MOUVEMENT, COMMENTAIRE) VALUES
 (1, 1, 3,    'REASSORT',   5, '2026-10-01 09:00:00', 'Livraison fournisseur'),
 (1, 1, 3,    'VENTE',     -1, '2026-10-05 14:20:00', 'Commande n°1'),
 (1, 6, 3,    'VENTE',     -2, '2026-10-05 14:20:00', 'Commande n°1'),
 (1, 9, NULL, 'VENTE',     -1, '2026-10-12 09:05:00', 'Commande n°2 (en ligne)'),
 (1, 10, NULL,'VENTE',     -1, '2026-10-12 09:05:00', 'Commande n°2 (en ligne)'),
 (1, 3, 2,    'INVENTAIRE',-1, '2026-10-30 18:00:00', 'Écart constaté à l''inventaire');

INSERT INTO COMMANDE (ID_COMMANDE, ID_CLIENT, ID_VENDEUR, ID_MAGASIN, DATE_COMMANDE, STATUT, MODE_PAIEMENT) VALUES
 (1, 5,    3,    1, '2026-10-05 14:20:00', 'TERMINEE',  'CB'),
 (2, 6,    NULL, 1, '2026-10-12 09:05:00', 'PAYEE',     'CB'),
 (3, 5,    4,    2, '2026-10-20 16:40:00', 'TERMINEE',  'CB'),
 (4, 7,    NULL, 1, '2026-11-02 11:10:00', 'EN_ATTENTE', NULL),
 (5, NULL, 4,    2, '2026-11-03 17:30:00', 'TERMINEE',  'ESPECES'),
 (6, 6,    NULL, 1, '2026-09-18 10:00:00', 'ANNULEE',    NULL);

INSERT INTO LIGNE_COMMANDE (ID_COMMANDE, ID_VARIANT, QUANTITE, PRIX_UNITAIRE, PRIX_ACHAT_UNITAIRE) VALUES
 (1, 1, 1, 129.90, 65.00), (1, 6, 2, 29.90, 10.00),
 (2, 9, 1, 39.90, 20.00),  (2, 10, 1, 59.90, 25.00),
 (3, 12, 1, 149.90, 75.00),
 (4, 4, 1, 99.90, 50.00),  (4, 7, 1, 29.90, 10.00),
 (5, 2, 1, 129.90, 65.00),
 (6, 16, 2, 24.90, 9.00);

INSERT INTO AVIS (ID_PRODUIT, ID_UTILISATEUR, NOTE_AVIS, COMMENTAIRE_AVIS, DATE_AVIS) VALUES
 (1, 5, 5, 'Très confortables, parfaites pour mes sorties longues.', '2026-10-15 18:00:00'),
 (4, 6, 4, 'Bon rapport qualité-prix.',                              '2026-10-18 20:30:00'),
 (6, 5, 5, 'Excellente accroche, imperméables.',                     '2026-10-28 10:15:00');

INSERT INTO FAVORI (ID_UTILISATEUR, ID_PRODUIT) VALUES
 (5, 2), (6, 1), (7, 5);

INSERT INTO LIGNE_PANIER (ID_UTILISATEUR, ID_VARIANT, QUANTITE) VALUES
 (7, 10, 1), (6, 13, 1);


-- =============================================================================
--  COMPTE MYSQL UTILISÉ PAR L'APPLICATION ANDROID
--  L'app ne se connecte jamais en root : ce compte n'a accès qu'à la base sporteo
--  et ne peut ni créer ni supprimer de tables.
--  mysql_native_password : compatible avec le driver JDBC 5.1 utilisé sur Android.
-- =============================================================================

CREATE USER IF NOT EXISTS 'sporteo_app'@'%' IDENTIFIED WITH mysql_native_password BY 'Sporteo2026!';
GRANT SELECT, INSERT, UPDATE, DELETE ON sporteo.* TO 'sporteo_app'@'%';
FLUSH PRIVILEGES;
