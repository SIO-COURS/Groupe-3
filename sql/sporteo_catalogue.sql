-- =====================================================================
-- Sporteo - Mission 2 : tables du catalogue (MySQL / WAMP ou Docker)
-- Tables : UNIVERS, CATEGORIE, MARQUE, PRODUIT, VARIANT, MAGASIN, STOCK
-- Import : phpMyAdmin > base sporteo > Importer.
--
-- ATTENTION : ce script SUPPRIME puis recrée ces 7 tables uniquement
-- (les autres tables de la base, ex. UTILISATEUR, ne sont pas touchées).
-- Si l'équipe a déjà créé certaines de ces tables avec d'autres colonnes,
-- aligner les noms de colonnes ci-dessous avant de l'importer.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS sporteo CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE sporteo;

DROP TABLE IF EXISTS STOCK;
DROP TABLE IF EXISTS VARIANT;
DROP TABLE IF EXISTS PRODUIT;
DROP TABLE IF EXISTS MAGASIN;
DROP TABLE IF EXISTS MARQUE;
DROP TABLE IF EXISTS CATEGORIE;
DROP TABLE IF EXISTS UNIVERS;

-- ---------------------------------------------------------------------
-- Structure
-- ---------------------------------------------------------------------
CREATE TABLE UNIVERS (
    ID_UNIVERS  INT UNSIGNED NOT NULL AUTO_INCREMENT,
    NOM_UNIVERS VARCHAR(60)  NOT NULL,
    PRIMARY KEY (ID_UNIVERS),
    UNIQUE KEY uq_univers_nom (NOM_UNIVERS)
) ENGINE=InnoDB;

CREATE TABLE CATEGORIE (
    ID_CATEGORIE  INT UNSIGNED NOT NULL AUTO_INCREMENT,
    NOM_CATEGORIE VARCHAR(60)  NOT NULL,
    ID_UNIVERS    INT UNSIGNED NOT NULL,
    PRIMARY KEY (ID_CATEGORIE),
    UNIQUE KEY uq_categorie (ID_UNIVERS, NOM_CATEGORIE),
    CONSTRAINT fk_categorie_univers FOREIGN KEY (ID_UNIVERS) REFERENCES UNIVERS (ID_UNIVERS)
) ENGINE=InnoDB;

CREATE TABLE MARQUE (
    ID_MARQUE  INT UNSIGNED NOT NULL AUTO_INCREMENT,
    NOM_MARQUE VARCHAR(60)  NOT NULL,
    PRIMARY KEY (ID_MARQUE),
    UNIQUE KEY uq_marque_nom (NOM_MARQUE)
) ENGINE=InnoDB;

CREATE TABLE PRODUIT (
    ID_PRODUIT          INT UNSIGNED  NOT NULL AUTO_INCREMENT,
    NOM_PRODUIT         VARCHAR(100)  NOT NULL,
    DESCRIPTION_PRODUIT VARCHAR(1000) NULL,
    PRIX_PRODUIT        DECIMAL(8,2)  NOT NULL,
    ACTIF_PRODUIT       TINYINT(1)    NOT NULL DEFAULT 1,   -- 1 = visible dans l'app, 0 = masqué
    ID_CATEGORIE        INT UNSIGNED  NOT NULL,
    ID_MARQUE           INT UNSIGNED  NOT NULL,
    PRIMARY KEY (ID_PRODUIT),
    KEY idx_produit_categorie (ID_CATEGORIE),
    KEY idx_produit_marque (ID_MARQUE),
    CONSTRAINT fk_produit_categorie FOREIGN KEY (ID_CATEGORIE) REFERENCES CATEGORIE (ID_CATEGORIE),
    CONSTRAINT fk_produit_marque    FOREIGN KEY (ID_MARQUE)    REFERENCES MARQUE (ID_MARQUE)
) ENGINE=InnoDB;

-- Une variante = une combinaison taille/couleur d'un produit (EF-T-06)
CREATE TABLE VARIANT (
    ID_VARIANT      INT UNSIGNED NOT NULL AUTO_INCREMENT,
    ID_PRODUIT      INT UNSIGNED NOT NULL,
    TAILLE_VARIANT  VARCHAR(20)  NOT NULL,
    COULEUR_VARIANT VARCHAR(30)  NOT NULL,
    PRIMARY KEY (ID_VARIANT),
    UNIQUE KEY uq_variant (ID_PRODUIT, TAILLE_VARIANT, COULEUR_VARIANT),
    CONSTRAINT fk_variant_produit FOREIGN KEY (ID_PRODUIT) REFERENCES PRODUIT (ID_PRODUIT)
) ENGINE=InnoDB;

CREATE TABLE MAGASIN (
    ID_MAGASIN  INT UNSIGNED NOT NULL AUTO_INCREMENT,
    NOM_MAGASIN VARCHAR(60)  NOT NULL,
    PRIMARY KEY (ID_MAGASIN),
    UNIQUE KEY uq_magasin_nom (NOM_MAGASIN)
) ENGINE=InnoDB;

-- Pas de ligne = 0 en stock dans ce magasin (l'app utilise un LEFT JOIN)
CREATE TABLE STOCK (
    ID_VARIANT     INT UNSIGNED NOT NULL,
    ID_MAGASIN     INT UNSIGNED NOT NULL,
    QUANTITE_STOCK INT UNSIGNED NOT NULL DEFAULT 0,
    PRIMARY KEY (ID_VARIANT, ID_MAGASIN),
    CONSTRAINT fk_stock_variant FOREIGN KEY (ID_VARIANT) REFERENCES VARIANT (ID_VARIANT),
    CONSTRAINT fk_stock_magasin FOREIGN KEY (ID_MAGASIN) REFERENCES MAGASIN (ID_MAGASIN)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Données du catalogue
-- Les lignes marquées [DEMO] servent aux tests de la review : ne pas les
-- modifier (Running = 3 produits, recherche « chaussures » = 3 produits,
-- Road Pro 42 Noir : Lyon 4 / Paris 8, Run Light 42 Bleu : rupture).
-- Les 2 magasins sont volontairement conservés (l'affichage du stock en dépend).
-- ---------------------------------------------------------------------
INSERT INTO UNIVERS (ID_UNIVERS, NOM_UNIVERS) VALUES
 (1, 'Running'), (2, 'Fitness'), (3, 'Cyclisme'), (4, 'Natation'),
 (5, 'Randonnée'), (6, 'Sports collectifs'), (7, 'Sports de raquette');

INSERT INTO CATEGORIE (ID_CATEGORIE, NOM_CATEGORIE, ID_UNIVERS) VALUES
 (1, 'Chaussures', 1), (2, 'Vêtements', 1),                          -- [DEMO]
 (3, 'Chaussures', 2), (4, 'Accessoires', 2),
 (5, 'Casques', 3),
 (6, 'Lunettes', 4),
 (7, 'Sacs', 5),
 (8, 'Ballons', 6),
 (9, 'Raquettes', 7),
 (10, 'Musculation', 2), (11, 'Vêtements', 2),
 (12, 'Vélos', 3), (13, 'Vêtements', 3), (14, 'Accessoires', 3),
 (15, 'Maillots de bain', 4), (16, 'Accessoires', 4),
 (17, 'Bâtons', 5), (18, 'Vestes et polaires', 5), (19, 'Tentes', 5),
 (20, 'Maillots', 6), (21, 'Protections', 6),
 (22, 'Balles et volants', 7), (23, 'Accessoires', 7);

INSERT INTO MARQUE (ID_MARQUE, NOM_MARQUE) VALUES
 (1, 'Sporteo'), (2, 'Altis'), (3, 'Velox'),
 (4, 'Aquara'), (5, 'Trekko'), (6, 'Kinetik'), (7, 'Smash');

INSERT INTO PRODUIT (ID_PRODUIT, NOM_PRODUIT, DESCRIPTION_PRODUIT, PRIX_PRODUIT, ACTIF_PRODUIT, ID_CATEGORIE, ID_MARQUE) VALUES
 -- [DEMO] produits d'origine
 (1, 'Chaussures Run Light',   'Chaussure de running légère pour les sorties rapides.',            89.90, 1, 1, 2),
 (2, 'Chaussures Road Pro',    'Amorti renforcé pour le bitume et les longues distances.',        129.90, 1, 1, 3),
 (3, 'Short Running Flex',     'Short respirant avec poche zippée.',                               24.90, 1, 2, 1),
 (4, 'Coupe-vent Running 2024','Ancienne collection, retirée de la vente.',                        59.90, 0, 2, 1),
 (5, 'Chaussures Gym Trainer', 'Stabilité latérale pour la salle et le cross-training.',           79.90, 1, 3, 2),
 (6, 'Tapis de yoga',          'Tapis antidérapant 6 mm.',                                         19.90, 1, 4, 1),
 (7, 'Casque Route Aero',      'Casque ventilé et aérodynamique.',                                 69.90, 1, 5, 3),
 (8, 'Lunettes de natation',   'Verres anti-buée, réglables.',                                     14.90, 1, 6, 1),
 (9, 'Sac à dos 30 L',         'Sac de randonnée avec poche à eau.',                               49.90, 1, 7, 2),
 (10,'Ballon de football',     'Taille 5, coutures renforcées.',                                   17.90, 1, 8, 1),
 (11,'Raquette de padel',      'Carbone, mousse moyenne.',                                        119.90, 1, 9, 3),
 -- Fitness
 (12,'Haltères réglables 2x10 kg','Disques en fonte, barres chromées, serrage rapide.',            59.00, 1, 10, 6),
 (13,'Bandes élastiques x5',   'Cinq niveaux de résistance, avec pochette.',                       16.90, 1, 10, 1),
 (14,'Kettlebell fonte',       'Poignée large, base plate antidérapante.',                         34.90, 1, 10, 6),
 (15,'Brassière Fit Motion',   'Maintien moyen, séchage rapide.',                                  29.90, 1, 11, 2),
 (16,'Legging Gym Seamless',   'Sans coutures, taille haute, opaque.',                             34.90, 1, 11, 2),
 (17,'Corde à sauter Speed',   'Câble acier, roulements à billes.',                                 8.90, 1, 4, 1),
 (18,'Rouleau de massage',     'Mousse haute densité, 33 cm, pour la récupération.',               22.00, 1, 4, 6),
 -- Cyclisme
 (19,'Vélo de route Aero 500', 'Cadre aluminium, fourche carbone, 22 vitesses.',                  899.00, 1, 12, 3),
 (20,'VTT Trail 27.5',         'Suspension 120 mm, freins à disque hydrauliques.',                649.00, 1, 12, 3),
 (21,'Maillot cycliste Pro',   'Tissu respirant, 3 poches dorsales.',                              49.90, 1, 13, 3),
 (22,'Cuissard à bretelles',   'Peau de chamois haute densité.',                                   59.90, 1, 13, 3),
 (23,'Gourde isotherme 750 ml','Acier inoxydable, garde le froid 24 h.',                            19.90, 1, 14, 1),
 (24,'Éclairage LED avant/arrière','Rechargeable USB, 5 modes.',                                   24.90, 1, 14, 3),
 (25,'Casque VTT Enduro',      'Visière réglable, protection arrière renforcée.',                  89.90, 1, 5, 3),
 (26,'Casque Route 2023',      'Ancienne collection, retirée de la vente.',                        49.90, 0, 5, 3),
 -- Natation
 (27,'Maillot de bain Swim Pro','Résistant au chlore, coupe sportive.',                            34.90, 1, 15, 4),
 (28,'Jammer Competition',     'Compression légère, homologué compétition.',                       29.90, 1, 15, 4),
 (29,'Bonnet de bain silicone','Souple et résistant.',                                              7.90, 1, 16, 4),
 (30,'Planche de natation',    'Mousse EVA, prise en main facile.',                                12.90, 1, 16, 4),
 (31,'Lunettes Mirror Race',   'Verres miroir, joint double.',                                     24.90, 1, 6, 4),
 -- Randonnée
 (32,'Bâtons de marche alu',   'Réglables 105-135 cm, la paire.',                                  39.90, 1, 17, 5),
 (33,'Veste imperméable Trek 3L','Membrane 3 couches, coutures étanches.',                         129.90, 1, 18, 5),
 (34,'Polaire Mountain 200',   'Chaude et légère, zip 1/4.',                                       34.90, 1, 18, 5),
 (35,'Tente 2 places Fast Pitch','Montage en 2 minutes, double toit.',                            149.90, 1, 19, 5),
 (36,'Sac à dos 50 L Expédition','Dos réglable, housse de pluie intégrée.',                         99.90, 1, 7, 5),
 -- Sports collectifs
 (37,'Ballon de basket T7',    'Grip intérieur/extérieur.',                                        24.90, 1, 8, 1),
 (38,'Ballon de handball T2',  'Revêtement synthétique, bonne prise en main.',                     19.90, 1, 8, 2),
 (39,'Maillot de football Club','Tissu respirant, coupe ajustée.',                                 29.90, 1, 20, 1),
 (40,'Protège-tibias Light',   'Coque légère, chaussette intégrée.',                               12.90, 1, 21, 2),
 -- Sports de raquette
 (41,'Raquette de tennis Power 100','Tamis 100 po², 300 g.',                                      149.90, 1, 9, 7),
 (42,'Raquette de badminton Feather','Cadre graphite, 82 g.',                                       39.90, 1, 9, 7),
 (43,'Balles de tennis x4',    'Tube pressurisé, tous terrains.',                                   7.90, 1, 22, 7),
 (44,'Volants plume x6',       'Vol stable, pour club et compétition.',                            14.90, 1, 22, 7),
 (45,'Surgrips x3',            'Absorbants, fins.',                                                 6.90, 1, 23, 7),
 (46,'Thermobag 6 raquettes',  'Compartiment isotherme, bretelles sac à dos.',                     49.90, 1, 23, 7);

INSERT INTO VARIANT (ID_VARIANT, ID_PRODUIT, TAILLE_VARIANT, COULEUR_VARIANT) VALUES
 -- [DEMO]
 (1, 1, '42', 'Bleu'), (2, 1, '42', 'Noir'), (3, 1, '43', 'Bleu'),
 (4, 2, '42', 'Noir'), (5, 2, '43', 'Noir'),
 (6, 3, 'M', 'Noir'),  (7, 3, 'L', 'Noir'),  (8, 3, 'M', 'Bleu'),
 (9, 4, 'M', 'Noir'),
 (10, 5, '42', 'Gris'),
 (11, 6, 'Unique', 'Violet'),
 (12, 7, 'M', 'Blanc'), (13, 7, 'L', 'Blanc'),
 (14, 8, 'Unique', 'Bleu'),
 (15, 9, 'Unique', 'Vert'),
 (16, 10, '5', 'Blanc'),
 (17, 11, 'Unique', 'Noir'),
 -- nouveaux produits
 (18, 12, 'Unique', 'Noir'),
 (19, 13, 'Unique', 'Multicolore'),
 (20, 14, '12 kg', 'Noir'), (21, 14, '16 kg', 'Noir'),
 (22, 15, 'S', 'Noir'), (23, 15, 'M', 'Noir'), (24, 15, 'M', 'Rose'),
 (25, 16, 'S', 'Noir'), (26, 16, 'M', 'Noir'), (27, 16, 'L', 'Gris'),
 (28, 17, 'Unique', 'Noir'),
 (29, 18, 'Unique', 'Bleu'),
 (30, 19, 'M', 'Rouge'), (31, 19, 'L', 'Rouge'), (32, 19, 'L', 'Noir'),
 (33, 20, 'M', 'Vert'), (34, 20, 'L', 'Vert'),
 (35, 21, 'M', 'Bleu'), (36, 21, 'L', 'Bleu'),
 (37, 22, 'M', 'Noir'), (38, 22, 'L', 'Noir'),
 (39, 23, 'Unique', 'Argent'), (40, 23, 'Unique', 'Noir'),
 (41, 24, 'Unique', 'Noir'),
 (42, 25, 'M', 'Noir'), (43, 25, 'L', 'Gris'),
 (44, 26, 'M', 'Rouge'),
 (45, 27, '38', 'Bleu'), (46, 27, '40', 'Noir'),
 (47, 28, 'M', 'Noir'), (48, 28, 'L', 'Noir'),
 (49, 29, 'Unique', 'Blanc'), (50, 29, 'Unique', 'Rouge'),
 (51, 30, 'Unique', 'Bleu'),
 (52, 31, 'Unique', 'Argent'),
 (53, 32, 'Unique', 'Gris'),
 (54, 33, 'M', 'Rouge'), (55, 33, 'L', 'Rouge'), (56, 33, 'L', 'Noir'),
 (57, 34, 'M', 'Gris'), (58, 34, 'L', 'Bleu'),
 (59, 35, 'Unique', 'Vert'),
 (60, 36, 'Unique', 'Gris'),
 (61, 37, '7', 'Orange'),
 (62, 38, '2', 'Bleu'),
 (63, 39, 'S', 'Bleu'), (64, 39, 'M', 'Bleu'), (65, 39, 'L', 'Bleu'),
 (66, 40, 'S', 'Noir'), (67, 40, 'M', 'Noir'),
 (68, 41, 'Grip 2', 'Noir'), (69, 41, 'Grip 3', 'Noir'),
 (70, 42, 'Unique', 'Blanc'),
 (71, 43, 'Unique', 'Jaune'),
 (72, 44, 'Unique', 'Blanc'),
 (73, 45, 'Unique', 'Blanc'), (74, 45, 'Unique', 'Noir'),
 (75, 46, 'Unique', 'Rouge');

INSERT INTO MAGASIN (ID_MAGASIN, NOM_MAGASIN) VALUES (1, 'Paris'), (2, 'Lyon');

-- Pas de ligne = 0 en stock dans ce magasin.
-- [DEMO] variante 1 (Run Light 42 Bleu) : Paris = 0, aucune ligne pour Lyon -> rupture partout
-- [DEMO] variante 4 (Road Pro 42 Noir)  : Paris 8, Lyon 4
INSERT INTO STOCK (ID_VARIANT, ID_MAGASIN, QUANTITE_STOCK) VALUES
 (1, 1, 0),
 (2, 1, 5), (2, 2, 2),
 (3, 1, 3),
 (4, 1, 8), (4, 2, 4),
 (5, 1, 2), (5, 2, 0),
 (6, 1, 10), (7, 2, 6), (8, 1, 1),
 (9, 1, 4),
 (10, 1, 7), (10, 2, 3),
 (11, 1, 12), (11, 2, 9),
 (12, 1, 5), (13, 2, 2),
 (14, 1, 20),
 (15, 2, 8),
 (16, 1, 15), (16, 2, 15),
 (17, 1, 3),
 (18, 1, 6), (18, 2, 4),
 (19, 1, 25), (19, 2, 18),
 (20, 1, 5), (21, 2, 3),
 (22, 1, 7), (23, 1, 9), (23, 2, 6), (24, 2, 0),
 (25, 1, 4), (26, 1, 8), (26, 2, 5), (27, 2, 2),
 (28, 1, 30), (28, 2, 22),
 (29, 1, 10), (29, 2, 10),
 (30, 1, 1), (31, 2, 2), (32, 1, 0),
 (33, 1, 2), (34, 2, 1),
 (35, 1, 6), (36, 1, 4), (36, 2, 3),
 (37, 1, 5), (38, 2, 5),
 (39, 1, 14), (40, 1, 9), (40, 2, 11),
 (41, 1, 13), (41, 2, 7),
 (42, 1, 3), (43, 2, 2),
 (44, 1, 1),
 (45, 1, 6), (46, 2, 4),
 (47, 1, 5), (48, 1, 3), (48, 2, 3),
 (49, 1, 40), (50, 2, 25),
 (51, 1, 12), (51, 2, 8),
 (52, 1, 7),
 (53, 1, 9), (53, 2, 6),
 (54, 1, 2), (55, 2, 3), (56, 1, 0),
 (57, 1, 8), (58, 2, 5),
 (59, 1, 2), (59, 2, 1),
 (60, 2, 4),
 (61, 1, 10), (61, 2, 7),
 (62, 1, 6),
 (63, 1, 8), (64, 1, 10), (64, 2, 6), (65, 2, 4),
 (66, 1, 12), (67, 2, 9),
 (68, 1, 2), (69, 2, 1),
 (70, 1, 5), (70, 2, 5),
 (71, 1, 30), (71, 2, 24),
 (72, 1, 15),
 (73, 1, 20), (74, 2, 18),
 (75, 1, 3);

-- ---------------------------------------------------------------------
-- Compte applicatif (utilisé par l'appli) : lecture seule, jamais root.
-- Le mot de passe n'est PAS écrit ici : il est dans le fichier .env (DB_MOT_DE_PASSE).
--
-- WAMP : à faire une seule fois dans phpMyAdmin > SQL, en remplaçant MOT_DE_PASSE
-- par la valeur de DB_MOT_DE_PASSE du .env (mysql_native_password car le pilote
-- 5.1.49 ne gère pas le mode par défaut de MySQL 8.4) :
--   CREATE USER IF NOT EXISTS 'sporteo_app'@'%' IDENTIFIED WITH mysql_native_password BY 'MOT_DE_PASSE';
--   GRANT SELECT ON sporteo.* TO 'sporteo_app'@'%';
--   FLUSH PRIVILEGES;
--
-- Docker : rien à faire, le compte est créé automatiquement depuis le .env.
-- ---------------------------------------------------------------------
