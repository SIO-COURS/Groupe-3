-- =============================================================================
--  SPORTEO - Catalogue enrichi + compte administrateur
--  Ordre d'exécution :
--    1. sporteo_mlr1.sql          (structure + jeu de test de l'équipe)
--    2. jeu_test_mission1.sql     (comptes complémentaires)
--    3. ce fichier
--  Peut être relancé sans erreur (INSERT IGNORE).
--
--  Ne touche pas au jeu de test de la démo de review (produits 1 à 10) :
--  rien n'est ajouté dans l'univers Running, aucun nouveau nom ne contient
--  « chaussures » et il n'y a pas de nouveau magasin.
-- =============================================================================

USE sporteo;

-- -----------------------------------------------------------------------------
--  Compte administrateur : identifiant « root », mot de passe « root »
--  Rôle DIRECTION (le plus haut des 4 rôles), non rattaché à un magasin.
--  Compte de développement uniquement : à supprimer ou changer avant une démo publique.
-- -----------------------------------------------------------------------------
INSERT INTO UTILISATEUR
 (ID_UTILISATEUR, ID_ROLE, EMAIL_UTILISATEUR, MDP_UTILISATEUR, NOM_UTILISATEUR, PRENOM_UTILISATEUR,
  CONSENTEMENT_RGPD, DATE_CONSENTEMENT) VALUES
 (9, 4, 'root', '$2y$10$FBcv4jog4Z8Gugt3KsWy4Ofws.pHeZ57zy0KUCyVCq991MCUs604y', 'Admin', 'Admin', 1, NOW())
ON DUPLICATE KEY UPDATE ID_ROLE = 4, MDP_UTILISATEUR = VALUES(MDP_UTILISATEUR);

INSERT IGNORE INTO EMPLOYE (ID_UTILISATEUR, ID_MAGASIN, DATE_CONTRAT) VALUES (9, NULL, CURDATE());

-- -----------------------------------------------------------------------------
--  Catalogue
--  Univers : 1 Running, 2 Fitness, 3 Cyclisme, 4 Randonnée, 5 Natation,
--            6 Sports collectifs, 7 Sports de raquette
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO CATEGORIE (ID_CATEGORIE, ID_UNIVERS, NOM_CATEGORIE) VALUES
 (9, 2, 'Accessoires fitness'), (10, 2, 'Textile fitness'),
 (11, 3, 'Vélos'), (12, 3, 'Textile cyclisme'), (13, 3, 'Accessoires vélo'),
 (14, 4, 'Sacs à dos'), (15, 4, 'Vestes et polaires'), (16, 4, 'Tentes et bivouac'),
 (17, 5, 'Accessoires natation'),
 (18, 6, 'Maillots et protections'),
 (19, 7, 'Balles et volants'), (20, 7, 'Accessoires raquette');

INSERT IGNORE INTO MARQUE (ID_MARQUE, NOM_MARQUE) VALUES
 (7, 'Sporteo'), (8, 'Velox'), (9, 'Trekko');

INSERT IGNORE INTO PRODUIT
 (ID_PRODUIT, ID_CATEGORIE, ID_MARQUE, NOM_PRODUIT, DESC_PRODUIT, PRIX_VENTE_PRODUIT, PRIX_ACHAT_PRODUIT, ACTIF_PRODUIT) VALUES
 -- Fitness
 (11, 3, 7, 'Kettlebell fonte',             'Poignée large, base plate antidérapante.',           34.90,  15.00, 1),
 (12, 3, 7, 'Bandes élastiques x5',         'Cinq niveaux de résistance, avec pochette.',         16.90,   6.00, 1),
 (13, 9, 7, 'Tapis de yoga 6 mm',           'Antidérapant, avec sangle de transport.',            19.90,   7.00, 1),
 (14, 9, 7, 'Corde à sauter Speed',         'Câble acier, roulements à billes.',                   8.90,   3.00, 1),
 (15, 9, 7, 'Rouleau de massage',           'Mousse haute densité, 33 cm.',                       22.00,   8.00, 1),
 (16, 10, 2, 'Legging Gym Seamless',        'Sans coutures, taille haute, opaque.',               34.90,  14.00, 1),
 (17, 10, 1, 'Brassière Fit Motion',        'Maintien moyen, séchage rapide.',                    29.90,  11.00, 1),
 -- Cyclisme
 (18, 11, 8, 'Vélo de route Aero 500',      'Cadre aluminium, fourche carbone, 22 vitesses.',    899.00, 520.00, 1),
 (19, 11, 8, 'VTT Trail 27.5',              'Suspension 120 mm, freins à disque hydrauliques.',  649.00, 380.00, 1),
 (20, 12, 8, 'Maillot cycliste Pro',        'Tissu respirant, 3 poches dorsales.',                49.90,  18.00, 1),
 (21, 12, 8, 'Cuissard à bretelles',        'Peau de chamois haute densité.',                     59.90,  22.00, 1),
 (22, 13, 7, 'Gourde isotherme 750 ml',     'Acier inoxydable, garde le froid 24 h.',             19.90,   6.00, 1),
 (23, 13, 8, 'Éclairage LED avant/arrière', 'Rechargeable USB, 5 modes.',                         24.90,   9.00, 1),
 (24, 4, 8, 'Casque VTT Enduro',            'Visière réglable, protection arrière renforcée.',    89.90,  40.00, 1),
 (45, 4, 8, 'Casque Route 2023',            'Ancienne collection, retirée du catalogue.',         49.90,  20.00, 0),
 -- Randonnée
 (25, 14, 4, 'Sac à dos 30 L',              'Poche à eau, dos ventilé.',                          49.90,  20.00, 1),
 (26, 14, 4, 'Sac à dos 50 L Expédition',   'Dos réglable, housse de pluie intégrée.',            99.90,  45.00, 1),
 (27, 15, 4, 'Veste imperméable Trek 3L',   'Membrane 3 couches, coutures étanches.',            129.90,  60.00, 1),
 (28, 15, 9, 'Polaire Mountain 200',        'Chaude et légère, zip 1/4.',                         34.90,  13.00, 1),
 (29, 16, 9, 'Tente 2 places Fast Pitch',   'Montage en 2 minutes, double toit.',                149.90,  70.00, 1),
 (30, 16, 9, 'Bâtons de marche alu',        'Réglables 105-135 cm, la paire.',                    39.90,  15.00, 1),
 -- Natation
 (31, 6, 5, 'Jammer Competition',           'Compression légère, homologué compétition.',         29.90,  12.00, 1),
 (32, 17, 5, 'Lunettes de natation Mirror', 'Verres miroir anti-buée, joint double.',             24.90,   8.00, 1),
 (33, 17, 5, 'Bonnet de bain silicone',     'Souple et résistant.',                                7.90,   2.00, 1),
 (34, 17, 5, 'Planche de natation',         'Mousse EVA, prise en main facile.',                  12.90,   4.00, 1),
 -- Sports collectifs
 (35, 7, 2, 'Ballon de basket T7',          'Grip intérieur/extérieur.',                          24.90,   9.00, 1),
 (36, 7, 7, 'Ballon de handball T2',        'Revêtement synthétique, bonne prise en main.',       19.90,   7.00, 1),
 (37, 18, 1, 'Maillot de football Club',    'Tissu respirant, coupe ajustée.',                    29.90,  11.00, 1),
 (38, 18, 2, 'Protège-tibias Light',        'Coque légère, chaussette intégrée.',                 12.90,   4.00, 1),
 -- Sports de raquette
 (39, 8, 6, 'Raquette de badminton Feather','Cadre graphite, 82 g.',                              39.90,  16.00, 1),
 (40, 8, 6, 'Raquette de padel Carbon',     'Carbone, mousse moyenne.',                          119.90,  55.00, 1),
 (41, 19, 6, 'Balles de tennis x4',         'Tube pressurisé, tous terrains.',                     7.90,   3.00, 1),
 (42, 19, 6, 'Volants plume x6',            'Vol stable, pour club et compétition.',              14.90,   6.00, 1),
 (43, 20, 6, 'Surgrips x3',                 'Absorbants, fins.',                                   6.90,   2.00, 1),
 (44, 20, 6, 'Thermobag 6 raquettes',       'Compartiment isotherme, bretelles sac à dos.',       49.90,  20.00, 1);

INSERT IGNORE INTO VARIANT (ID_VARIANT, ID_PRODUIT, TAILLE, COULEUR) VALUES
 (20, 11, '12 kg', 'Noir'), (21, 11, '16 kg', 'Noir'),
 (22, 12, 'Unique', 'Multicolore'),
 (23, 13, 'Unique', 'Violet'), (24, 13, 'Unique', 'Bleu'),
 (25, 14, 'Unique', 'Noir'),
 (26, 15, 'Unique', 'Bleu'),
 (27, 16, 'S', 'Noir'), (28, 16, 'M', 'Noir'), (29, 16, 'L', 'Gris'),
 (30, 17, 'S', 'Noir'), (31, 17, 'M', 'Rose'),
 (32, 18, 'M', 'Rouge'), (33, 18, 'L', 'Rouge'), (34, 18, 'L', 'Noir'),
 (35, 19, 'M', 'Vert'), (36, 19, 'L', 'Vert'),
 (37, 20, 'M', 'Bleu'), (38, 20, 'L', 'Bleu'),
 (39, 21, 'M', 'Noir'), (40, 21, 'L', 'Noir'),
 (41, 22, 'Unique', 'Argent'), (42, 22, 'Unique', 'Noir'),
 (43, 23, 'Unique', 'Noir'),
 (44, 24, 'M', 'Noir'), (45, 24, 'L', 'Gris'),
 (46, 25, 'Unique', 'Vert'),
 (47, 26, 'Unique', 'Gris'),
 (48, 27, 'M', 'Rouge'), (49, 27, 'L', 'Rouge'), (50, 27, 'L', 'Noir'),
 (51, 28, 'M', 'Gris'), (52, 28, 'L', 'Bleu'),
 (53, 29, 'Unique', 'Vert'),
 (54, 30, 'Unique', 'Gris'),
 (55, 31, 'M', 'Noir'), (56, 31, 'L', 'Noir'),
 (57, 32, 'Unique', 'Argent'),
 (58, 33, 'Unique', 'Blanc'), (59, 33, 'Unique', 'Rouge'),
 (60, 34, 'Unique', 'Bleu'),
 (61, 35, '7', 'Orange'),
 (62, 36, '2', 'Bleu'),
 (63, 37, 'S', 'Bleu'), (64, 37, 'M', 'Bleu'), (65, 37, 'L', 'Bleu'),
 (66, 38, 'S', 'Noir'), (67, 38, 'M', 'Noir'),
 (68, 39, 'Unique', 'Blanc'),
 (69, 40, 'Unique', 'Noir'),
 (70, 41, 'Unique', 'Jaune'),
 (71, 42, 'Unique', 'Blanc'),
 (72, 43, 'Unique', 'Blanc'), (73, 43, 'Unique', 'Noir'),
 (74, 44, 'Unique', 'Rouge'),
 (75, 45, 'M', 'Rouge');

-- Magasins : 1 = Paris Centre, 2 = Lyon Part-Dieu. Pas de ligne = 0 en stock.
INSERT IGNORE INTO STOCK (ID_MAGASIN, ID_VARIANT, QUANTITE) VALUES
 (1, 20, 5), (2, 21, 3),
 (1, 22, 25), (2, 22, 18),
 (1, 23, 12), (2, 24, 9),
 (1, 25, 30), (2, 25, 22),
 (1, 26, 10), (2, 26, 10),
 (1, 27, 4), (1, 28, 8), (2, 28, 5), (2, 29, 2),
 (1, 30, 7), (2, 31, 0),
 (1, 32, 1), (2, 33, 2), (1, 34, 0),
 (1, 35, 2), (2, 36, 1),
 (1, 37, 6), (1, 38, 4), (2, 38, 3),
 (1, 39, 5), (2, 40, 5),
 (1, 41, 14), (1, 42, 9), (2, 42, 11),
 (1, 43, 13), (2, 43, 7),
 (1, 44, 3), (2, 45, 2),
 (1, 46, 8), (2, 46, 6),
 (1, 47, 2), (2, 47, 1),
 (1, 48, 2), (2, 49, 3), (1, 50, 0),
 (1, 51, 8), (2, 52, 5),
 (1, 53, 2), (2, 53, 1),
 (1, 54, 9), (2, 54, 6),
 (1, 55, 5), (1, 56, 3), (2, 56, 3),
 (1, 57, 7),
 (1, 58, 40), (2, 59, 25),
 (1, 60, 12), (2, 60, 8),
 (1, 61, 10), (2, 61, 7),
 (1, 62, 6),
 (1, 63, 8), (1, 64, 10), (2, 64, 6), (2, 65, 4),
 (1, 66, 12), (2, 67, 9),
 (1, 68, 5), (2, 68, 5),
 (1, 69, 3),
 (1, 70, 30), (2, 70, 24),
 (1, 71, 15),
 (1, 72, 20), (2, 73, 18),
 (1, 74, 3),
 (1, 75, 2);
