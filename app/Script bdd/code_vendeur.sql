-- =============================================================================
--  SPORTEO - Code vendeur
--  À exécuter APRÈS compte_admin.sql. Peut être relancé sans erreur.
--
--  Pour entrer dans l'espace vendeur, un employé donne son email, son mot de passe
--  ET son code vendeur. Un client n'a pas de code : il ne peut donc pas y entrer.
--  Le script demande le droit ALTER : le lancer avec le compte root de MySQL.
-- =============================================================================

USE sporteo;

-- -----------------------------------------------------------------------------
--  Nouvelle colonne EMPLOYE.CODE_VENDEUR (unique)
--  MySQL n'a pas « ADD COLUMN IF NOT EXISTS » : on regarde d'abord si elle existe.
-- -----------------------------------------------------------------------------
SET @existe := (SELECT COUNT(*) FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = 'employe'
                  AND COLUMN_NAME = 'CODE_VENDEUR');
SET @maj := IF(@existe = 0,
               'ALTER TABLE EMPLOYE ADD COLUMN CODE_VENDEUR VARCHAR(10) NULL, ADD UNIQUE KEY UQ_EMPLOYE_CODE (CODE_VENDEUR)',
               'DO 0');
PREPARE requete FROM @maj;
EXECUTE requete;
DEALLOCATE PREPARE requete;

-- -----------------------------------------------------------------------------
--  Codes des employés du jeu de test (VD = vendeur, RM = responsable, DR = direction)
-- -----------------------------------------------------------------------------
UPDATE EMPLOYE e
JOIN UTILISATEUR u ON u.ID_UTILISATEUR = e.ID_UTILISATEUR
SET e.CODE_VENDEUR = CASE u.EMAIL_UTILISATEUR
    WHEN 'sophie.bernard@sporteo.test' THEN 'VD4827'
    WHEN 'lucas.petit@sporteo.test'    THEN 'VD3916'
    WHEN 'paul.durand@sporteo.test'    THEN 'RM2604'
    WHEN 'nina.garcia@sporteo.test'    THEN 'RM7158'
    WHEN 'claire.martin@sporteo.test'  THEN 'DR1093'
    WHEN 'root'                        THEN 'DR9001'
    ELSE e.CODE_VENDEUR
END;

-- Un employé ajouté à la main reçoit un code construit avec son numéro.
UPDATE EMPLOYE SET CODE_VENDEUR = CONCAT('VD', 10000 + ID_UTILISATEUR) WHERE CODE_VENDEUR IS NULL;

-- -----------------------------------------------------------------------------
--  Libellés de l'historique du stock : plus de parenthèses à l'écran
-- -----------------------------------------------------------------------------
UPDATE MOUVEMENT_STOCK SET COMMENTAIRE = REPLACE(COMMENTAIRE, ' (en ligne)', ' en ligne')
WHERE COMMENTAIRE LIKE '% (en ligne)';
