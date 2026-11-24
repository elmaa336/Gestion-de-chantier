-- phpMyAdmin SQL Dump
-- version 5.2.3
-- https://www.phpmyadmin.net/
--
-- Hôte : 127.0.0.1
-- Généré le : jeu. 29 oct. 2026 à 20:55
-- Version du serveur : 10.11.16-MariaDB
-- Version de PHP : 8.3.36

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Base de données : `gestion_de_chantier`
--

-- --------------------------------------------------------

--
-- Structure de la table `affectation`
--

CREATE TABLE `affectation` (
  `id_affectation` int(11) NOT NULL,
  `id_ouvrier` int(11) NOT NULL,
  `id_chantier` int(11) NOT NULL,
  `date_debut` date NOT NULL,
  `date_fin` date DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Structure de la table `affectation_materiel`
--

CREATE TABLE `affectation_materiel` (
  `id_aff_materiel` int(11) NOT NULL,
  `id_materiel` int(11) NOT NULL,
  `id_chantier` int(11) NOT NULL,
  `date_debut` date NOT NULL,
  `date_fin` date DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Structure de la table `alerte`
--

CREATE TABLE `alerte` (
  `id_alerte` int(11) NOT NULL,
  `id_chantier` int(11) DEFAULT NULL,
  `id_materiau` int(11) DEFAULT NULL,
  `type_alerte` varchar(100) NOT NULL,
  `message` text NOT NULL,
  `date_creation` datetime NOT NULL DEFAULT current_timestamp(),
  `lu` tinyint(1) NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Structure de la table `categorie_depense`
--

CREATE TABLE `categorie_depense` (
  `id_categorie` int(11) NOT NULL,
  `libelle` varchar(100) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Déchargement des données de la table `categorie_depense`
--

INSERT INTO `categorie_depense` (`id_categorie`, `libelle`) VALUES
(2, 'Carburant'),
(4, 'Divers'),
(1, 'Matériaux'),
(3, 'Outillage');

-- --------------------------------------------------------

--
-- Structure de la table `chantier`
--

CREATE TABLE `chantier` (
  `id_chantier` int(11) NOT NULL,
  `nom` varchar(150) NOT NULL,
  `client` varchar(150) NOT NULL,
  `adresse` text DEFAULT NULL,
  `budget_previsionnel` decimal(15,2) DEFAULT 0.00,
  `etat` varchar(50) DEFAULT 'En cours',
  `date_debut` date DEFAULT NULL,
  `date_fin_prevue` date DEFAULT NULL,
  `id_chef` int(11) DEFAULT NULL,
  `id_conducteur` int(11) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Structure de la table `depense`
--

CREATE TABLE `depense` (
  `id_depense` int(11) NOT NULL,
  `id_chantier` int(11) NOT NULL,
  `id_categorie` int(11) NOT NULL,
  `id_fournisseur` int(11) DEFAULT NULL,
  `id_user` int(11) NOT NULL,
  `libelle` varchar(255) NOT NULL,
  `montant` decimal(12,2) NOT NULL,
  `date_depense` date NOT NULL,
  `ref_facture` varchar(100) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Structure de la table `fournisseur`
--

CREATE TABLE `fournisseur` (
  `id_fournisseur` int(11) NOT NULL,
  `nom` varchar(150) NOT NULL,
  `telephone` varchar(30) DEFAULT NULL,
  `adresse` text DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Structure de la table `materiau`
--

CREATE TABLE `materiau` (
  `id_materiau` int(11) NOT NULL,
  `nom` varchar(150) NOT NULL,
  `unite` varchar(50) NOT NULL,
  `quantite_stock` decimal(12,2) NOT NULL DEFAULT 0.00,
  `seuil_minimum` decimal(12,2) NOT NULL DEFAULT 0.00,
  `prix_unitaire` decimal(12,2) NOT NULL DEFAULT 0.00
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Structure de la table `materiel`
--

CREATE TABLE `materiel` (
  `id_materiel` int(11) NOT NULL,
  `nom` varchar(150) NOT NULL,
  `reference` varchar(100) NOT NULL,
  `etat` varchar(50) DEFAULT 'Bon état',
  `disponible` tinyint(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Structure de la table `mouvement_stock`
--

CREATE TABLE `mouvement_stock` (
  `id_mouvement` int(11) NOT NULL,
  `id_materiau` int(11) NOT NULL,
  `id_chantier` int(11) DEFAULT NULL,
  `id_fournisseur` int(11) DEFAULT NULL,
  `id_user` int(11) NOT NULL,
  `type_mouvement` varchar(50) NOT NULL,
  `quantite` decimal(12,2) NOT NULL,
  `date_mouvement` date NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Structure de la table `ouvrier`
--

CREATE TABLE `ouvrier` (
  `id_ouvrier` int(11) NOT NULL,
  `nom` varchar(100) NOT NULL,
  `prenom` varchar(100) NOT NULL,
  `cin` varchar(30) NOT NULL,
  `telephone` varchar(30) DEFAULT NULL,
  `salaire_jour` decimal(10,2) NOT NULL DEFAULT 0.00,
  `id_qualification` int(11) NOT NULL,
  `actif` tinyint(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Structure de la table `paie`
--

CREATE TABLE `paie` (
  `id_paie` int(11) NOT NULL,
  `id_ouvrier` int(11) NOT NULL,
  `mois` int(11) NOT NULL,
  `annee` int(11) NOT NULL,
  `jours_travailles` int(11) NOT NULL DEFAULT 0,
  `montant_total` decimal(12,2) NOT NULL DEFAULT 0.00,
  `date_calcul` date NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Structure de la table `phase`
--

CREATE TABLE `phase` (
  `id_phase` int(11) NOT NULL,
  `id_chantier` int(11) NOT NULL,
  `nom` varchar(150) NOT NULL,
  `ordre` int(11) NOT NULL,
  `date_debut` date DEFAULT NULL,
  `date_fin_prevue` date DEFAULT NULL,
  `etat` varchar(50) DEFAULT 'A faire'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Structure de la table `pointage`
--

CREATE TABLE `pointage` (
  `id_pointage` int(11) NOT NULL,
  `id_ouvrier` int(11) NOT NULL,
  `id_chantier` int(11) NOT NULL,
  `id_user` int(11) NOT NULL,
  `date_pointage` date NOT NULL,
  `statut` varchar(50) DEFAULT 'Present',
  `heures` decimal(4,2) DEFAULT 8.00
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Structure de la table `qualification`
--

CREATE TABLE `qualification` (
  `id_qualification` int(11) NOT NULL,
  `libelle` varchar(100) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Déchargement des données de la table `qualification`
--

INSERT INTO `qualification` (`id_qualification`, `libelle`) VALUES
(2, 'Électricien'),
(1, 'Maçon'),
(4, 'Peintre'),
(3, 'Plombier');

-- --------------------------------------------------------

--
-- Structure de la table `role`
--

CREATE TABLE `role` (
  `id_role` int(11) NOT NULL,
  `libelle` varchar(100) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Déchargement des données de la table `role`
--

INSERT INTO `role` (`id_role`, `libelle`) VALUES
(1, 'ADMIN'),
(2, 'CHEF_CHANTIER'),
(3, 'CONDUCTEUR');

-- --------------------------------------------------------

--
-- Structure de la table `tache`
--

CREATE TABLE `tache` (
  `id_tache` int(11) NOT NULL,
  `id_phase` int(11) NOT NULL,
  `id_ouvrier_responsable` int(11) DEFAULT NULL,
  `titre` varchar(150) NOT NULL,
  `date_debut` date DEFAULT NULL,
  `date_fin_prevue` date DEFAULT NULL,
  `date_fin_reelle` date DEFAULT NULL,
  `avancement` int(11) DEFAULT 0,
  `statut` varchar(50) DEFAULT 'A faire'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Structure de la table `utilisateur`
--

CREATE TABLE `utilisateur` (
  `id_user` int(11) NOT NULL,
  `nom` varchar(150) NOT NULL,
  `login` varchar(100) NOT NULL,
  `mot_de_passe_hash` varchar(255) NOT NULL,
  `id_role` int(11) NOT NULL,
  `actif` tinyint(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Déchargement des données de la table `utilisateur`
--

INSERT INTO `utilisateur` (`id_user`, `nom`, `login`, `mot_de_passe_hash`, `id_role`, `actif`) VALUES
(1, 'Administrateur', 'admin', 'admin123', 1, 1);

--
-- Index pour les tables déchargées
--

--
-- Index pour la table `affectation`
--
ALTER TABLE `affectation`
  ADD PRIMARY KEY (`id_affectation`),
  ADD KEY `fk_aff_ouvrier` (`id_ouvrier`),
  ADD KEY `fk_aff_chantier` (`id_chantier`);

--
-- Index pour la table `affectation_materiel`
--
ALTER TABLE `affectation_materiel`
  ADD PRIMARY KEY (`id_aff_materiel`),
  ADD KEY `fk_aff_mat_materiel` (`id_materiel`),
  ADD KEY `fk_aff_mat_chantier` (`id_chantier`);

--
-- Index pour la table `alerte`
--
ALTER TABLE `alerte`
  ADD PRIMARY KEY (`id_alerte`),
  ADD KEY `fk_alerte_chantier` (`id_chantier`),
  ADD KEY `fk_alerte_materiau` (`id_materiau`);

--
-- Index pour la table `categorie_depense`
--
ALTER TABLE `categorie_depense`
  ADD PRIMARY KEY (`id_categorie`),
  ADD UNIQUE KEY `libelle` (`libelle`);

--
-- Index pour la table `chantier`
--
ALTER TABLE `chantier`
  ADD PRIMARY KEY (`id_chantier`),
  ADD KEY `fk_chantier_chef` (`id_chef`),
  ADD KEY `fk_chantier_conducteur` (`id_conducteur`);

--
-- Index pour la table `depense`
--
ALTER TABLE `depense`
  ADD PRIMARY KEY (`id_depense`),
  ADD KEY `fk_dep_chantier` (`id_chantier`),
  ADD KEY `fk_dep_cat` (`id_categorie`),
  ADD KEY `fk_dep_fournisseur` (`id_fournisseur`),
  ADD KEY `fk_dep_user` (`id_user`);

--
-- Index pour la table `fournisseur`
--
ALTER TABLE `fournisseur`
  ADD PRIMARY KEY (`id_fournisseur`);

--
-- Index pour la table `materiau`
--
ALTER TABLE `materiau`
  ADD PRIMARY KEY (`id_materiau`);

--
-- Index pour la table `materiel`
--
ALTER TABLE `materiel`
  ADD PRIMARY KEY (`id_materiel`),
  ADD UNIQUE KEY `reference` (`reference`);

--
-- Index pour la table `mouvement_stock`
--
ALTER TABLE `mouvement_stock`
  ADD PRIMARY KEY (`id_mouvement`),
  ADD KEY `fk_mvt_materiau` (`id_materiau`),
  ADD KEY `fk_mvt_chantier` (`id_chantier`),
  ADD KEY `fk_mvt_fournisseur` (`id_fournisseur`),
  ADD KEY `fk_mvt_user` (`id_user`);

--
-- Index pour la table `ouvrier`
--
ALTER TABLE `ouvrier`
  ADD PRIMARY KEY (`id_ouvrier`),
  ADD UNIQUE KEY `cin` (`cin`),
  ADD KEY `fk_ouvrier_qualif` (`id_qualification`);

--
-- Index pour la table `paie`
--
ALTER TABLE `paie`
  ADD PRIMARY KEY (`id_paie`),
  ADD KEY `fk_paie_ouvrier` (`id_ouvrier`);

--
-- Index pour la table `phase`
--
ALTER TABLE `phase`
  ADD PRIMARY KEY (`id_phase`),
  ADD KEY `fk_phase_chantier` (`id_chantier`);

--
-- Index pour la table `pointage`
--
ALTER TABLE `pointage`
  ADD PRIMARY KEY (`id_pointage`),
  ADD KEY `fk_pointage_ouvrier` (`id_ouvrier`),
  ADD KEY `fk_pointage_chantier` (`id_chantier`),
  ADD KEY `fk_pointage_user` (`id_user`);

--
-- Index pour la table `qualification`
--
ALTER TABLE `qualification`
  ADD PRIMARY KEY (`id_qualification`),
  ADD UNIQUE KEY `libelle` (`libelle`);

--
-- Index pour la table `role`
--
ALTER TABLE `role`
  ADD PRIMARY KEY (`id_role`),
  ADD UNIQUE KEY `libelle` (`libelle`);

--
-- Index pour la table `tache`
--
ALTER TABLE `tache`
  ADD PRIMARY KEY (`id_tache`),
  ADD KEY `fk_tache_phase` (`id_phase`),
  ADD KEY `idx_tache_ouvrier_responsable` (`id_ouvrier_responsable`);

--
-- Index pour la table `utilisateur`
--
ALTER TABLE `utilisateur`
  ADD PRIMARY KEY (`id_user`),
  ADD UNIQUE KEY `login` (`login`),
  ADD KEY `fk_user_role` (`id_role`);

--
-- AUTO_INCREMENT pour les tables déchargées
--

--
-- AUTO_INCREMENT pour la table `affectation`
--
ALTER TABLE `affectation`
  MODIFY `id_affectation` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `affectation_materiel`
--
ALTER TABLE `affectation_materiel`
  MODIFY `id_aff_materiel` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `alerte`
--
ALTER TABLE `alerte`
  MODIFY `id_alerte` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `categorie_depense`
--
ALTER TABLE `categorie_depense`
  MODIFY `id_categorie` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- AUTO_INCREMENT pour la table `chantier`
--
ALTER TABLE `chantier`
  MODIFY `id_chantier` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `depense`
--
ALTER TABLE `depense`
  MODIFY `id_depense` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `fournisseur`
--
ALTER TABLE `fournisseur`
  MODIFY `id_fournisseur` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `materiau`
--
ALTER TABLE `materiau`
  MODIFY `id_materiau` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `materiel`
--
ALTER TABLE `materiel`
  MODIFY `id_materiel` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `mouvement_stock`
--
ALTER TABLE `mouvement_stock`
  MODIFY `id_mouvement` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `ouvrier`
--
ALTER TABLE `ouvrier`
  MODIFY `id_ouvrier` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `paie`
--
ALTER TABLE `paie`
  MODIFY `id_paie` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `phase`
--
ALTER TABLE `phase`
  MODIFY `id_phase` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `pointage`
--
ALTER TABLE `pointage`
  MODIFY `id_pointage` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `qualification`
--
ALTER TABLE `qualification`
  MODIFY `id_qualification` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=5;

--
-- AUTO_INCREMENT pour la table `role`
--
ALTER TABLE `role`
  MODIFY `id_role` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=4;

--
-- AUTO_INCREMENT pour la table `tache`
--
ALTER TABLE `tache`
  MODIFY `id_tache` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `utilisateur`
--
ALTER TABLE `utilisateur`
  MODIFY `id_user` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=2;

--
-- Contraintes pour les tables déchargées
--

--
-- Contraintes pour la table `affectation`
--
ALTER TABLE `affectation`
  ADD CONSTRAINT `fk_aff_chantier` FOREIGN KEY (`id_chantier`) REFERENCES `chantier` (`id_chantier`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_aff_ouvrier` FOREIGN KEY (`id_ouvrier`) REFERENCES `ouvrier` (`id_ouvrier`) ON DELETE CASCADE;

--
-- Contraintes pour la table `affectation_materiel`
--
ALTER TABLE `affectation_materiel`
  ADD CONSTRAINT `fk_aff_mat_chantier` FOREIGN KEY (`id_chantier`) REFERENCES `chantier` (`id_chantier`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_aff_mat_materiel` FOREIGN KEY (`id_materiel`) REFERENCES `materiel` (`id_materiel`) ON DELETE CASCADE;

--
-- Contraintes pour la table `alerte`
--
ALTER TABLE `alerte`
  ADD CONSTRAINT `fk_alerte_chantier` FOREIGN KEY (`id_chantier`) REFERENCES `chantier` (`id_chantier`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_alerte_materiau` FOREIGN KEY (`id_materiau`) REFERENCES `materiau` (`id_materiau`) ON DELETE CASCADE;

--
-- Contraintes pour la table `chantier`
--
ALTER TABLE `chantier`
  ADD CONSTRAINT `fk_chantier_chef` FOREIGN KEY (`id_chef`) REFERENCES `ouvrier` (`id_ouvrier`) ON DELETE SET NULL,
  ADD CONSTRAINT `fk_chantier_conducteur` FOREIGN KEY (`id_conducteur`) REFERENCES `utilisateur` (`id_user`) ON DELETE SET NULL;

--
-- Contraintes pour la table `depense`
--
ALTER TABLE `depense`
  ADD CONSTRAINT `fk_dep_cat` FOREIGN KEY (`id_categorie`) REFERENCES `categorie_depense` (`id_categorie`),
  ADD CONSTRAINT `fk_dep_chantier` FOREIGN KEY (`id_chantier`) REFERENCES `chantier` (`id_chantier`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_dep_fournisseur` FOREIGN KEY (`id_fournisseur`) REFERENCES `fournisseur` (`id_fournisseur`) ON DELETE SET NULL,
  ADD CONSTRAINT `fk_dep_user` FOREIGN KEY (`id_user`) REFERENCES `utilisateur` (`id_user`);

--
-- Contraintes pour la table `mouvement_stock`
--
ALTER TABLE `mouvement_stock`
  ADD CONSTRAINT `fk_mvt_chantier` FOREIGN KEY (`id_chantier`) REFERENCES `chantier` (`id_chantier`) ON DELETE SET NULL,
  ADD CONSTRAINT `fk_mvt_fournisseur` FOREIGN KEY (`id_fournisseur`) REFERENCES `fournisseur` (`id_fournisseur`) ON DELETE SET NULL,
  ADD CONSTRAINT `fk_mvt_materiau` FOREIGN KEY (`id_materiau`) REFERENCES `materiau` (`id_materiau`),
  ADD CONSTRAINT `fk_mvt_user` FOREIGN KEY (`id_user`) REFERENCES `utilisateur` (`id_user`);

--
-- Contraintes pour la table `ouvrier`
--
ALTER TABLE `ouvrier`
  ADD CONSTRAINT `fk_ouvrier_qualif` FOREIGN KEY (`id_qualification`) REFERENCES `qualification` (`id_qualification`);

--
-- Contraintes pour la table `paie`
--
ALTER TABLE `paie`
  ADD CONSTRAINT `fk_paie_ouvrier` FOREIGN KEY (`id_ouvrier`) REFERENCES `ouvrier` (`id_ouvrier`) ON DELETE CASCADE;

--
-- Contraintes pour la table `phase`
--
ALTER TABLE `phase`
  ADD CONSTRAINT `fk_phase_chantier` FOREIGN KEY (`id_chantier`) REFERENCES `chantier` (`id_chantier`) ON DELETE CASCADE;

--
-- Contraintes pour la table `pointage`
--
ALTER TABLE `pointage`
  ADD CONSTRAINT `fk_pointage_chantier` FOREIGN KEY (`id_chantier`) REFERENCES `chantier` (`id_chantier`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_pointage_ouvrier` FOREIGN KEY (`id_ouvrier`) REFERENCES `ouvrier` (`id_ouvrier`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_pointage_user` FOREIGN KEY (`id_user`) REFERENCES `utilisateur` (`id_user`);

--
-- Contraintes pour la table `tache`
--
ALTER TABLE `tache`
  ADD CONSTRAINT `fk_tache_phase` FOREIGN KEY (`id_phase`) REFERENCES `phase` (`id_phase`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_tache_ouvrier_responsable` FOREIGN KEY (`id_ouvrier_responsable`) REFERENCES `ouvrier` (`id_ouvrier`) ON DELETE SET NULL;

--
-- Contraintes pour la table `utilisateur`
--
ALTER TABLE `utilisateur`
  ADD CONSTRAINT `fk_user_role` FOREIGN KEY (`id_role`) REFERENCES `role` (`id_role`);
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
