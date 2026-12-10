<div align="center">

# 🏗️ Gestion de Chantier

**Application de bureau Java pour centraliser le suivi des chantiers du BTP**
Ouvriers · Pointage · Salaires · Tâches · Stock · Matériel · Dépenses · Alertes · Rapports

![Java](https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![JDBC](https://img.shields.io/badge/JDBC-Connector%2FJ-005C84?style=for-the-badge)
![MVC](https://img.shields.io/badge/Architecture-MVC-2ea44f?style=for-the-badge)
![Statut](https://img.shields.io/badge/Phase%201-Conception-blue?style=for-the-badge)

</div>

---

## 📌 Sommaire

1. [Contexte et problématique](#-contexte-et-problématique)
2. [Fonctionnalités](#-fonctionnalités)
3. [Utilisateurs et rôles](#-utilisateurs-et-rôles)
4. [Architecture](#-architecture)
5. [Base de données](#-base-de-données)
6. [Structure du dépôt](#-structure-du-dépôt)
7. [Installation et lancement](#-installation-et-lancement)
8. [Utilisation en réseau local](#-utilisation-en-réseau-local)
9. [Avancement du projet](#-avancement-du-projet)
10. [L'équipe](#-léquipe)

---

## 🎯 Contexte et problématique

Dans de nombreuses PME du bâtiment, le suivi des chantiers repose encore sur des cahiers papier, des fichiers Excel dispersés et des échanges par téléphone. Les conséquences sont connues : informations éparpillées, erreurs de calcul des salaires, stock approximatif, dépassements de budget détectés trop tard et manque de visibilité sur l'avancement réel.

> **Problématique :** comment concevoir et développer une application de bureau en Java qui centralise le suivi des chantiers (ouvriers, tâches, stock, matériel et dépenses) afin de réduire les retards, de maîtriser le budget et de faciliter la prise de décision ?

---

## ✨ Fonctionnalités

| Module | Description |
|---|---|
| 🔐 **Authentification et rôles** | Connexion par compte personnel, droits d'accès selon le rôle |
| 🏢 **Chantiers** | Nom, adresse, budget prévisionnel, état, phases |
| ✅ **Tâches et planning** | Dates, responsable, avancement, détection des retards |
| 👷 **Ouvriers** | Fiches, qualifications, affectation aux chantiers |
| 🕒 **Pointage et salaires** | Présences quotidiennes, calcul automatique des salaires |
| 📦 **Stock et matériel** | Entrées et sorties, seuil minimal, inventaire, affectation du matériel |
| 💰 **Dépenses et budget** | Enregistrement des dépenses, comparaison prévisionnel / réel |
| 🔔 **Alertes** | Retard de tâche, dépassement de budget, stock minimal |
| 📊 **Rapports et tableau de bord** | Rapports PDF et Excel, indicateurs globaux |

---

## 👥 Utilisateurs et rôles

| Rôle | Mission dans l'application |
|---|---|
| **Directeur** | Supervise les chantiers, consulte les rapports, décide des budgets |
| **Chef de chantier** | Saisit le pointage et l'avancement, suit la consommation des matériaux |
| **Conducteur de travaux** | Planifie les tâches, affecte les ressources, veille aux délais |
| **Gestionnaire administratif et financier** | Suit les salaires, les dépenses et les factures |

> Les ouvriers ne sont pas des utilisateurs de l'application : leurs données sont saisies par les rôles ci-dessus.

---

## 🧱 Architecture

L'application suit le patron **MVC** et utilise une base **MySQL** partagée sur le réseau local, sans connexion Internet permanente.

```mermaid
flowchart LR
    V["View<br/>Interface graphique"] --> C["Controller<br/>Règles de gestion"]
    C --> D["DAO<br/>Accès aux données"]
    D --> J["JDBC"]
    J --> DB[("MySQL<br/>Gestion_de_chantier")]
    C --> M["Model<br/>Entités métier"]
```

| Couche | Rôle |
|---|---|
| `model` | Entités métier (Chantier, Ouvrier, Pointage, Materiau, Depense…) |
| `dao` | Requêtes SQL et opérations CRUD, une classe par entité |
| `controller` | Reçoit les actions de la vue, applique les règles de gestion |
| `view` | Fenêtres, formulaires et tableaux |
| `util` | Classes transverses, dont `DatabaseConnection` |

📄 Détails complets dans le [document d'architecture](docs/).

---

## 🗄️ Base de données

La base `Gestion_de_chantier` contient **18 tables** :

| Module | Tables |
|---|---|
| Utilisateurs | `role`, `utilisateur` |
| Chantiers | `chantier`, `phase`, `tache` |
| Main-d'œuvre | `qualification`, `ouvrier`, `affectation`, `pointage`, `paie` |
| Stock et matériel | `materiau`, `fournisseur`, `mouvement_stock`, `materiel`, `affectation_materiel` |
| Finances et suivi | `categorie_depense`, `depense`, `alerte` |

**Règles d'intégrité principales :** un seul pointage par ouvrier et par jour, une seule paie par ouvrier et par mois, avancement d'une tâche compris entre 0 et 100, mots de passe stockés sous forme hachée.

Les schémas MCD/MLD sont disponibles dans le dossier [`uml/`](uml/).

---

## 📁 Structure du dépôt

```text
gestion-de-chantier/
├── src/            # Code source Java (model, dao, controller, view, util)
├── Sql/            # Script database.sql de création de la base
├── Doc/           # Documents : exigences, architecture, rapport
├── Uml/            # MCD, MLD, diagrammes de classes, cas d'utilisation, séquences
├── Maquettes/      # Maquettes des écrans
└── README.md
```

<!-- À adapter : noms réels des dossiers du dépôt -->

---

## 🚀 Installation et lancement

### Prérequis

- **JDK 25** (dernière version LTS) installé
- **MySQL** ou **XAMPP** (MySQL + phpMyAdmin)
- **MySQL Connector/J** ajouté au projet
- Un IDE Java : IntelliJ IDEA, Eclipse ou NetBeans

### Étapes

1. **Cloner le dépôt**
   ```bash
   git clone <URL_DU_DEPOT>
   cd gestion-de-chantier
   ```
2. **Créer la base de données** : ouvrir phpMyAdmin, puis importer le script `sql/database.sql`. La base `Gestion_de_chantier` est créée avec ses 18 tables.
3. **Configurer la connexion** dans `DatabaseConnection.java` :
   ```java
   // URL JDBC, utilisateur et mot de passe MySQL
   jdbc:mysql://localhost:3306/Gestion_de_chantier
   ```
4. **Ajouter le pilote** MySQL Connector/J aux bibliothèques du projet.
5. **Lancer** la classe principale depuis l'IDE.

---

## 🌐 Utilisation en réseau local

Pour utiliser l'application sur plusieurs postes du bureau de chantier :

1. Choisir un poste **serveur** qui héberge MySQL et lui fixer une adresse IP statique.
2. Vérifier que MySQL accepte les connexions réseau (`bind-address`).
3. Créer un **utilisateur MySQL dédié** aux droits limités à la base `Gestion_de_chantier` (éviter `root`).
4. Autoriser le port **3306** dans le pare-feu du serveur.
5. Sur chaque poste **client**, remplacer `localhost` par l'adresse IP du serveur dans l'URL JDBC.
6. Tester la connexion depuis l'application.

---

## 📈 Avancement du projet

### Phase 1 : Conception

- [x] Problématique, QQOQCP et vision du produit
- [x] Modèle de données MCD / MLD (18 tables)
- [x] Base de données créée et testée (`Gestion_de_chantier`)
- [x] Document d'architecture (MVC, MySQL, JDBC, réseau local)
- [x] Diagramme de classes global
- [x] Diagramme de cas d'utilisation
- [x] Diagrammes de séquence
- [x] Maquettes des écrans
- [x] Rapport final et synthèse

### Critères de succès visés

- Rapport PDF ou Excel généré en moins de 10 secondes
- Calcul des salaires correct sur 100 % des cas de test
- Alertes déclenchées automatiquement (retard, budget, stock minimal)
- Données identiques sur tous les postes en test multi-utilisateurs
- Au moins 80 % des testeurs réalisent les opérations principales sans aide

---

## 🧑‍💻 L'équipe

| Rôle | Membre | Responsabilité |
|:-:|---|---|
| **A** | Abdelghafour El Maalem | Chef de projet, architecture et base de données |
| **B** | Mohamed Reda Lahmid | Chantiers et tâches |
| **C** | Abdellah Bousetta | Ouvriers, pointage et salaires |
| **D** | Chaima Zerouali | Stock, matériel, dépenses et budget |
| **E** | Khaoula Douiali | Rapports, alertes, interface et tests |

**Établissement :** Faculté des Sciences Appliquées de Taroudant, Université Ibn Zohr
**Encadrant :** Pr. Y. Es-Saady

---

<div align="center">

Projet universitaire · Application de bureau Java · 2026

</div>

## Itération 3 — Dépenses & suivi budgétaire

Un nouvel écran **Suivi budgétaire** est accessible depuis la navigation principale. Il propose :
- des indicateurs globaux (budget prévisionnel, dépenses réelles, solde et nombre de dépenses) ;
- une recherche multicritères par chantier, catégorie, fournisseur, dates, montants et texte libre ;
- des graphiques des dépenses réelles par catégorie, de leur évolution mensuelle et une comparaison budget/dépenses par chantier ;
- un rapport financier par chantier exportable au format CSV ;
- des tests unitaires des calculs de solde, de taux de consommation et de dépassement budgétaire.

**Limite du schéma actuel :** la table `categorie_depense` ne contient pas de budget prévisionnel par catégorie. Le graphique compare donc les dépenses réelles par catégorie, tandis que la comparaison budget prévisionnel / dépenses réelles est faite par chantier. Il ne faut pas interpréter un budget global de chantier comme un budget par catégorie.

Pour optimiser les filtres temporels, exécuter une seule fois `Sql/migration_iteration3_budget.sql` sur la base MySQL.
