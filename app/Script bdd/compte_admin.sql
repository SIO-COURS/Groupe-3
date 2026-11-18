-- =============================================================================
--  SPORTEO - Compte administrateur de l'application
--  À exécuter APRÈS sporteo_mlr1.sql et jeu_test_mission1.sql. Peut être relancé sans erreur.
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
