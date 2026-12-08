-- Run against an existing Gestion_de_chantier database; safe to rerun.
USE Gestion_de_chantier;

SET @chantier_has_client = (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'chantier'
    AND COLUMN_NAME = 'client'
);

SET @chantier_client_migration = IF(
  @chantier_has_client = 0,
  CONCAT(
    'ALTER TABLE `chantier` ADD COLUMN `client` VARCHAR(150) NOT NULL DEFAULT ',
    CHAR(39), CHAR(39),
    ' AFTER `nom`'
  ),
  'SELECT 1'
);

PREPARE add_chantier_client FROM @chantier_client_migration;
EXECUTE add_chantier_client;
DEALLOCATE PREPARE add_chantier_client;
