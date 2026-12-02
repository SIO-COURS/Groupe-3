-- =============================================================================
--  SPORTEO - Code vendeur
--  À exécuter APRÈS compte_admin.sql. Peut être relancé sans erreur.
--
--  Pour entrer dans l'espace vendeur, un employé donne son email, son mot de passe
--  ET son code vendeur. Un client n'a pas de code : il ne peut donc pas y entrer.
--  Ce script crée seulement la colonne. Les codes : codes_vendeur.local.sql (non versionné).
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
--  Les codes eux-mêmes ne sont PAS ici : ce fichier part sur GitHub.
--  Ils sont dans codes_vendeur.local.sql, ignoré par Git et gardé sur le PC.
--  Tant qu'un employé n'a pas de code, il ne peut pas entrer dans l'espace vendeur.
-- -----------------------------------------------------------------------------

-- -----------------------------------------------------------------------------
--  Libellés de l'historique du stock : plus de parenthèses à l'écran
-- -----------------------------------------------------------------------------
UPDATE MOUVEMENT_STOCK SET COMMENTAIRE = REPLACE(COMMENTAIRE, ' (en ligne)', ' en ligne')
WHERE COMMENTAIRE LIKE '% (en ligne)';
