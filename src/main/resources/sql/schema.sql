CREATE DATABASE IF NOT EXISTS Gestion_de_chantier
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;
USE Gestion_de_chantier;

CREATE TABLE IF NOT EXISTS `role` (
  `id_role` INT NOT NULL AUTO_INCREMENT,
  `libelle` VARCHAR(100) NOT NULL,
  PRIMARY KEY (`id_role`),
  UNIQUE KEY `uq_role_libelle` (`libelle`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `utilisateur` (
  `id_user` INT NOT NULL AUTO_INCREMENT,
  `nom` VARCHAR(150) NOT NULL,
  `login` VARCHAR(100) NOT NULL,
  `mot_de_passe_hash` VARCHAR(255) NOT NULL,
  `id_role` INT NOT NULL,
  `actif` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id_user`),
  UNIQUE KEY `uq_utilisateur_login` (`login`),
  KEY `idx_utilisateur_role` (`id_role`),
  CONSTRAINT `fk_user_role` FOREIGN KEY (`id_role`)
    REFERENCES `role` (`id_role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `qualification` (
  `id_qualification` INT NOT NULL AUTO_INCREMENT,
  `libelle` VARCHAR(100) NOT NULL,
  PRIMARY KEY (`id_qualification`),
  UNIQUE KEY `uq_qualification_libelle` (`libelle`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `fournisseur` (
  `id_fournisseur` INT NOT NULL AUTO_INCREMENT,
  `nom` VARCHAR(150) NOT NULL,
  `telephone` VARCHAR(30) DEFAULT NULL,
  `adresse` TEXT DEFAULT NULL,
  PRIMARY KEY (`id_fournisseur`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `categorie_depense` (
  `id_categorie` INT NOT NULL AUTO_INCREMENT,
  `libelle` VARCHAR(100) NOT NULL,
  PRIMARY KEY (`id_categorie`),
  UNIQUE KEY `uq_categorie_depense_libelle` (`libelle`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `chantier` (
  `id_chantier` INT NOT NULL AUTO_INCREMENT,
  `nom` VARCHAR(150) NOT NULL,
  `client` VARCHAR(150) NOT NULL,
  `adresse` TEXT DEFAULT NULL,
  `budget_previsionnel` DECIMAL(15,2) DEFAULT 0.00,
  `etat` VARCHAR(50) DEFAULT 'En cours',
  `date_debut` DATE DEFAULT NULL,
  `date_fin_prevue` DATE DEFAULT NULL,
  `id_chef` INT DEFAULT NULL,
  `id_conducteur` INT DEFAULT NULL,
  PRIMARY KEY (`id_chantier`),
  KEY `idx_chantier_chef` (`id_chef`),
  KEY `idx_chantier_conducteur` (`id_conducteur`),
  CONSTRAINT `fk_chantier_chef` FOREIGN KEY (`id_chef`)
    REFERENCES `utilisateur` (`id_user`) ON DELETE SET NULL,
  CONSTRAINT `fk_chantier_conducteur` FOREIGN KEY (`id_conducteur`)
    REFERENCES `utilisateur` (`id_user`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `materiau` (
  `id_materiau` INT NOT NULL AUTO_INCREMENT,
  `nom` VARCHAR(150) NOT NULL,
  `unite` VARCHAR(50) NOT NULL,
  `quantite_stock` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `seuil_minimum` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `prix_unitaire` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  PRIMARY KEY (`id_materiau`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `materiel` (
  `id_materiel` INT NOT NULL AUTO_INCREMENT,
  `nom` VARCHAR(150) NOT NULL,
  `reference` VARCHAR(100) NOT NULL,
  `etat` VARCHAR(50) DEFAULT 'Bon état',
  `disponible` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id_materiel`),
  UNIQUE KEY `uq_materiel_reference` (`reference`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `ouvrier` (
  `id_ouvrier` INT NOT NULL AUTO_INCREMENT,
  `nom` VARCHAR(100) NOT NULL,
  `prenom` VARCHAR(100) NOT NULL,
  `cin` VARCHAR(30) NOT NULL,
  `telephone` VARCHAR(30) DEFAULT NULL,
  `salaire_jour` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `id_qualification` INT NOT NULL,
  `actif` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id_ouvrier`),
  UNIQUE KEY `uq_ouvrier_cin` (`cin`),
  KEY `idx_ouvrier_qualification` (`id_qualification`),
  CONSTRAINT `fk_ouvrier_qualif` FOREIGN KEY (`id_qualification`)
    REFERENCES `qualification` (`id_qualification`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `phase` (
  `id_phase` INT NOT NULL AUTO_INCREMENT,
  `id_chantier` INT NOT NULL,
  `nom` VARCHAR(150) NOT NULL,
  `ordre` INT NOT NULL,
  `date_debut` DATE DEFAULT NULL,
  `date_fin_prevue` DATE DEFAULT NULL,
  `etat` VARCHAR(50) DEFAULT 'A faire',
  PRIMARY KEY (`id_phase`),
  KEY `idx_phase_chantier` (`id_chantier`),
  CONSTRAINT `fk_phase_chantier` FOREIGN KEY (`id_chantier`)
    REFERENCES `chantier` (`id_chantier`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `tache` (
  `id_tache` INT NOT NULL AUTO_INCREMENT,
  `id_phase` INT NOT NULL,
  `id_ouvrier_responsable` INT DEFAULT NULL,
  `titre` VARCHAR(150) NOT NULL,
  `date_debut` DATE DEFAULT NULL,
  `date_fin_prevue` DATE DEFAULT NULL,
  `date_fin_reelle` DATE DEFAULT NULL,
  `avancement` INT DEFAULT 0,
  `statut` VARCHAR(50) DEFAULT 'A faire',
  PRIMARY KEY (`id_tache`),
  KEY `idx_tache_phase` (`id_phase`),
  KEY `idx_tache_ouvrier_responsable` (`id_ouvrier_responsable`),
  CONSTRAINT `fk_tache_phase` FOREIGN KEY (`id_phase`)
    REFERENCES `phase` (`id_phase`) ON DELETE CASCADE,
  CONSTRAINT `fk_tache_ouvrier_responsable` FOREIGN KEY (`id_ouvrier_responsable`)
    REFERENCES `ouvrier` (`id_ouvrier`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `affectation` (
  `id_affectation` INT NOT NULL AUTO_INCREMENT,
  `id_ouvrier` INT NOT NULL,
  `id_chantier` INT NOT NULL,
  `date_debut` DATE NOT NULL,
  `date_fin` DATE DEFAULT NULL,
  PRIMARY KEY (`id_affectation`),
  KEY `idx_affectation_ouvrier` (`id_ouvrier`),
  KEY `idx_affectation_chantier` (`id_chantier`),
  CONSTRAINT `fk_aff_ouvrier` FOREIGN KEY (`id_ouvrier`)
    REFERENCES `ouvrier` (`id_ouvrier`) ON DELETE CASCADE,
  CONSTRAINT `fk_aff_chantier` FOREIGN KEY (`id_chantier`)
    REFERENCES `chantier` (`id_chantier`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `affectation_materiel` (
  `id_aff_materiel` INT NOT NULL AUTO_INCREMENT,
  `id_materiel` INT NOT NULL,
  `id_chantier` INT NOT NULL,
  `date_debut` DATE NOT NULL,
  `date_fin` DATE DEFAULT NULL,
  PRIMARY KEY (`id_aff_materiel`),
  KEY `idx_aff_mat_materiel` (`id_materiel`),
  KEY `idx_aff_mat_chantier` (`id_chantier`),
  CONSTRAINT `fk_aff_mat_materiel` FOREIGN KEY (`id_materiel`)
    REFERENCES `materiel` (`id_materiel`) ON DELETE CASCADE,
  CONSTRAINT `fk_aff_mat_chantier` FOREIGN KEY (`id_chantier`)
    REFERENCES `chantier` (`id_chantier`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `depense` (
  `id_depense` INT NOT NULL AUTO_INCREMENT,
  `id_chantier` INT NOT NULL,
  `id_categorie` INT NOT NULL,
  `id_fournisseur` INT DEFAULT NULL,
  `id_user` INT NOT NULL,
  `libelle` VARCHAR(255) NOT NULL,
  `montant` DECIMAL(12,2) NOT NULL,
  `date_depense` DATE NOT NULL,
  `ref_facture` VARCHAR(100) DEFAULT NULL,
  PRIMARY KEY (`id_depense`),
  KEY `idx_depense_chantier` (`id_chantier`),
  KEY `idx_depense_categorie` (`id_categorie`),
  KEY `idx_depense_fournisseur` (`id_fournisseur`),
  KEY `idx_depense_user` (`id_user`),
  CONSTRAINT `fk_dep_chantier` FOREIGN KEY (`id_chantier`)
    REFERENCES `chantier` (`id_chantier`) ON DELETE CASCADE,
  CONSTRAINT `fk_dep_cat` FOREIGN KEY (`id_categorie`)
    REFERENCES `categorie_depense` (`id_categorie`),
  CONSTRAINT `fk_dep_fournisseur` FOREIGN KEY (`id_fournisseur`)
    REFERENCES `fournisseur` (`id_fournisseur`) ON DELETE SET NULL,
  CONSTRAINT `fk_dep_user` FOREIGN KEY (`id_user`)
    REFERENCES `utilisateur` (`id_user`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `mouvement_stock` (
  `id_mouvement` INT NOT NULL AUTO_INCREMENT,
  `id_materiau` INT NOT NULL,
  `id_chantier` INT DEFAULT NULL,
  `id_fournisseur` INT DEFAULT NULL,
  `id_user` INT NOT NULL,
  `type_mouvement` VARCHAR(50) NOT NULL,
  `quantite` DECIMAL(12,2) NOT NULL,
  `date_mouvement` DATE NOT NULL,
  PRIMARY KEY (`id_mouvement`),
  KEY `idx_mvt_materiau` (`id_materiau`),
  KEY `idx_mvt_chantier` (`id_chantier`),
  KEY `idx_mvt_fournisseur` (`id_fournisseur`),
  KEY `idx_mvt_user` (`id_user`),
  CONSTRAINT `fk_mvt_materiau` FOREIGN KEY (`id_materiau`)
    REFERENCES `materiau` (`id_materiau`),
  CONSTRAINT `fk_mvt_chantier` FOREIGN KEY (`id_chantier`)
    REFERENCES `chantier` (`id_chantier`) ON DELETE SET NULL,
  CONSTRAINT `fk_mvt_fournisseur` FOREIGN KEY (`id_fournisseur`)
    REFERENCES `fournisseur` (`id_fournisseur`) ON DELETE SET NULL,
  CONSTRAINT `fk_mvt_user` FOREIGN KEY (`id_user`)
    REFERENCES `utilisateur` (`id_user`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `paie` (
  `id_paie` INT NOT NULL AUTO_INCREMENT,
  `id_ouvrier` INT NOT NULL,
  `mois` INT NOT NULL,
  `annee` INT NOT NULL,
  `jours_travailles` INT NOT NULL DEFAULT 0,
  `montant_total` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `date_calcul` DATE NOT NULL,
  PRIMARY KEY (`id_paie`),
  KEY `idx_paie_ouvrier` (`id_ouvrier`),
  CONSTRAINT `fk_paie_ouvrier` FOREIGN KEY (`id_ouvrier`)
    REFERENCES `ouvrier` (`id_ouvrier`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `pointage` (
  `id_pointage` INT NOT NULL AUTO_INCREMENT,
  `id_ouvrier` INT NOT NULL,
  `id_chantier` INT NOT NULL,
  `id_user` INT NOT NULL,
  `date_pointage` DATE NOT NULL,
  `statut` VARCHAR(50) DEFAULT 'Present',
  `heures` DECIMAL(4,2) DEFAULT 8.00,
  PRIMARY KEY (`id_pointage`),
  KEY `idx_pointage_ouvrier` (`id_ouvrier`),
  KEY `idx_pointage_chantier` (`id_chantier`),
  KEY `idx_pointage_user` (`id_user`),
  CONSTRAINT `fk_pointage_ouvrier` FOREIGN KEY (`id_ouvrier`)
    REFERENCES `ouvrier` (`id_ouvrier`) ON DELETE CASCADE,
  CONSTRAINT `fk_pointage_chantier` FOREIGN KEY (`id_chantier`)
    REFERENCES `chantier` (`id_chantier`) ON DELETE CASCADE,
  CONSTRAINT `fk_pointage_user` FOREIGN KEY (`id_user`)
    REFERENCES `utilisateur` (`id_user`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `alerte` (
  `id_alerte` INT NOT NULL AUTO_INCREMENT,
  `id_chantier` INT DEFAULT NULL,
  `id_materiau` INT DEFAULT NULL,
  `type_alerte` VARCHAR(100) NOT NULL,
  `message` TEXT NOT NULL,
  `date_creation` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `lu` TINYINT(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id_alerte`),
  KEY `idx_alerte_chantier` (`id_chantier`),
  KEY `idx_alerte_materiau` (`id_materiau`),
  CONSTRAINT `fk_alerte_chantier` FOREIGN KEY (`id_chantier`)
    REFERENCES `chantier` (`id_chantier`) ON DELETE CASCADE,
  CONSTRAINT `fk_alerte_materiau` FOREIGN KEY (`id_materiau`)
    REFERENCES `materiau` (`id_materiau`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

INSERT IGNORE INTO `role` (`libelle`) VALUES
  ('ADMIN'),
  ('CHEF_CHANTIER'),
  ('GESTIONNAIRE'),
  ('CONDUCTEUR');

INSERT IGNORE INTO `qualification` (`libelle`) VALUES
  ('Maçon'),
  ('Électricien'),
  ('Plombier'),
  ('Peintre');

INSERT IGNORE INTO `categorie_depense` (`libelle`) VALUES
  ('Matériaux'),
  ('Outillage'),
  ('Carburant'),
  ('Main d’œuvre'),
  ('Divers');

-- Development-only credentials are plain text, matching the existing seed format.
INSERT IGNORE INTO `utilisateur`
  (`nom`, `login`, `mot_de_passe_hash`, `id_role`, `actif`)
SELECT 'Administrateur', 'admin', 'admin123', `id_role`, 1
FROM `role` WHERE `libelle` = 'ADMIN';

INSERT IGNORE INTO `utilisateur`
  (`nom`, `login`, `mot_de_passe_hash`, `id_role`, `actif`)
SELECT 'Chef de chantier', 'chef', 'chef123', `id_role`, 1
FROM `role` WHERE `libelle` = 'CHEF_CHANTIER';

INSERT IGNORE INTO `utilisateur`
  (`nom`, `login`, `mot_de_passe_hash`, `id_role`, `actif`)
SELECT 'Gestionnaire', 'gestionnaire', 'gestionnaire123', `id_role`, 1
FROM `role` WHERE `libelle` = 'GESTIONNAIRE';
CREATE TABLE IF NOT EXISTS historique_tache (
  id_historique INT NOT NULL AUTO_INCREMENT,
  id_tache INT NOT NULL,
  id_utilisateur INT DEFAULT NULL,
  avancement_avant INT NOT NULL,
  avancement_apres INT NOT NULL,
  commentaire VARCHAR(500) DEFAULT NULL,
  date_modification DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_historique),
  KEY idx_historique_tache_date (id_tache, date_modification),
  CONSTRAINT fk_historique_tache FOREIGN KEY (id_tache)
    REFERENCES tache (id_tache) ON DELETE CASCADE,
  CONSTRAINT fk_historique_utilisateur FOREIGN KEY (id_utilisateur)
    REFERENCES utilisateur (id_user) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
