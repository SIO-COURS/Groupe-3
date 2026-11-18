-- =============================================================================
--  SPORTEO - Jeu de test complémentaire de la MISSION 1 (comptes, connexion, rôles)
--  À exécuter APRÈS sporteo_mlr1.sql (qui contient déjà 7 comptes de test).
--  Peut être relancé sans erreur.
--  Mot de passe des comptes : "password"
-- =============================================================================

USE sporteo;

-- Mot de passe oublié : un code EXPIRÉ (doit être refusé par l'application)
UPDATE UTILISATEUR
   SET TOKEN_RESET_MDP = '111111', EXPIRATION_TOKEN = NOW() - INTERVAL 1 HOUR
 WHERE EMAIL_UTILISATEUR = 'hugo.moreau@example.com';

-- Mot de passe oublié : un code VALABLE 24 h (doit être accepté une seule fois)
UPDATE UTILISATEUR
   SET TOKEN_RESET_MDP = '222222', EXPIRATION_TOKEN = NOW() + INTERVAL 1 DAY
 WHERE EMAIL_UTILISATEUR = 'lea.simon@example.com';

-- Une responsable rattachée au magasin de Lyon (pour vérifier que ID_MAGASIN = 2 remonte bien)
INSERT IGNORE INTO UTILISATEUR
 (ID_UTILISATEUR, ID_ROLE, EMAIL_UTILISATEUR, MDP_UTILISATEUR, NOM_UTILISATEUR, PRENOM_UTILISATEUR,
  ADRESSE_UTILISATEUR, CODEPOSTAL_UTILISATEUR, CONSENTEMENT_RGPD, DATE_CONSENTEMENT) VALUES
 (8, 3, 'nina.garcia@sporteo.test', '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
  'Garcia', 'Nina', '40 rue de la République', '69002', 1, NOW());

INSERT IGNORE INTO EMPLOYE (ID_UTILISATEUR, ID_MAGASIN, DATE_CONTRAT) VALUES
 (8, 2, '2022-05-02');
