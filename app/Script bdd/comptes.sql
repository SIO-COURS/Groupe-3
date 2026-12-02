-- =============================================================================
--  SPORTEO - Script 2/4 : les comptes de test (5 personnes)
--  À exécuter APRÈS sporteo_mlr1.sql.
--
--  root                       direction (tous les droits, tous les magasins)
--  vendeur.paris@sporteo.test vendeur, rattaché au magasin de Paris
--  vendeur.lyon@sporteo.test  vendeur, rattaché au magasin de Lyon
--  client.paris@example.com   client, magasin préféré : Paris
--  client.lyon@example.com    client, magasin préféré : Lyon
--
--  Mots de passe hachés en bcrypt (jamais en clair). Les codes vendeur ne sont PAS ici :
--  ils sont dans codes_vendeur.local.sql, fichier non versionné (.gitignore).
--  Téléphones en 06 39 98 : plage réservée par l'ARCEP aux œuvres de fiction.
-- =============================================================================

USE sporteo;

INSERT INTO UTILISATEUR
 (ID_UTILISATEUR, ID_ROLE, EMAIL_UTILISATEUR, MDP_UTILISATEUR, NOM_UTILISATEUR, PRENOM_UTILISATEUR,
  TELEPHONE_UTILISATEUR, ADRESSE_UTILISATEUR, CODEPOSTAL_UTILISATEUR, VILLE_UTILISATEUR,
  DATE_INSCRIPTION, CONSENTEMENT_RGPD, DATE_CONSENTEMENT) VALUES
 (1, 4, 'root', '$2y$10$FBcv4jog4Z8Gugt3KsWy4Ofws.pHeZ57zy0KUCyVCq991MCUs604y', 'Admin', 'Admin',
     NULL, NULL, NULL, NULL, CURDATE() - INTERVAL 800 DAY, 1, CURDATE() - INTERVAL 800 DAY),
 (2, 2, 'vendeur.paris@sporteo.test', '$2y$10$Fm70PIszItzYdFcUp1LjfeFHK6/HslOLm9K4sCx1jQ4ClR6fTaAJ2', 'Moreau', 'Julien',
     '06 39 98 10 01', '8 avenue Victoria', '75001', 'Paris', CURDATE() - INTERVAL 700 DAY, 1, CURDATE() - INTERVAL 700 DAY),
 (3, 2, 'vendeur.lyon@sporteo.test', '$2y$10$Fm70PIszItzYdFcUp1LjfeFHK6/HslOLm9K4sCx1jQ4ClR6fTaAJ2', 'Roux', 'Camille',
     '06 39 98 10 02', '3 rue Garibaldi', '69003', 'Lyon', CURDATE() - INTERVAL 600 DAY, 1, CURDATE() - INTERVAL 600 DAY),
 (4, 1, 'client.paris@example.com', '$2y$10$Clgm/37u4zjsZeyGQot6guo74uMB49wSMsCNpLyycF0odD8l6DzkW', 'Dubois', 'Léa',
     '06 39 98 20 01', '21 rue des Lilas', '75020', 'Paris', CURDATE() - INTERVAL 300 DAY, 1, CURDATE() - INTERVAL 300 DAY),
 (5, 1, 'client.lyon@example.com', '$2y$10$Clgm/37u4zjsZeyGQot6guo74uMB49wSMsCNpLyycF0odD8l6DzkW', 'Lambert', 'Hugo',
     '06 39 98 20 02', '14 cours Lafayette', '69003', 'Lyon', CURDATE() - INTERVAL 120 DAY, 1, CURDATE() - INTERVAL 120 DAY);

-- La direction n'a pas de magasin : elle choisit celui qu'elle consulte. Un vendeur n'a accès qu'au sien.
INSERT INTO EMPLOYE (ID_UTILISATEUR, ID_MAGASIN, DATE_CONTRAT) VALUES
 (1, NULL, CURDATE() - INTERVAL 800 DAY),
 (2, 1,    CURDATE() - INTERVAL 700 DAY),
 (3, 2,    CURDATE() - INTERVAL 600 DAY);

INSERT INTO CLIENT (ID_UTILISATEUR, ANNIV_CLIENT, ID_MAGASIN_PREFERE) VALUES
 (4, '1998-03-14', 1),
 (5, '1995-11-02', 2);
