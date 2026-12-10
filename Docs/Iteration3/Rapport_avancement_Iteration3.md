# Rapport d'avancement — Itération 3

## Objectif
Consolider les fonctionnalités opérationnelles de Gestion de Chantier : suivi budgétaire, recherche multicritère, indicateurs, tableaux de bord, qualité des données et tests.

## Fonctionnalités présentes dans le projet
- Suivi budgétaire par chantier à partir de `chantier.budget_previsionnel` et des dépenses enregistrées dans `depense`.
- Recherche multicritère des dépenses (chantier, catégorie, fournisseur, période, montant et texte), avec requêtes paramétrées.
- Indicateurs et graphiques de dépenses par catégorie, évolution mensuelle et comparaison budget/réalisé.
- Export CSV et rapport budgétaire par chantier.
- Séparation des responsabilités entre contrôleurs, DAO, modèles et services pour les modules concernés.
- Dialogues de confirmation et menus contextuels présents dans les composants de l'interface.
- Contrôles métier et tests unitaires du service budgétaire.

## Corrections complémentaires apportées
- Les lignes de pointage chargent maintenant le nom/prénom de l'ouvrier et le nom du chantier au lieu d'afficher uniquement leurs identifiants.
- Le DAO bloque un doublon de pointage pour le même ouvrier, le même chantier et la même date, y compris lors d'une modification.
- Les validations existantes des heures, du statut, de la date et de la session utilisateur sont conservées.

## Règle de calcul budgétaire
Le budget prévisionnel est défini au niveau du chantier. Le schéma actuel ne définit pas de budget prévisionnel par catégorie ; les graphiques par catégorie représentent donc les dépenses réelles uniquement. Aucun budget par catégorie n'est inventé.

## Vérifications à effectuer avant remise
1. Exécuter `mvn clean test` sur un poste disposant de Maven et du JDK configuré.
2. Configurer localement `db.properties` (ne pas versionner ce fichier ni son mot de passe).
3. Exécuter `mvn javafx:run` et tester les parcours d'ajout, modification, suppression, recherche et export.
4. Vérifier les migrations SQL sur une copie de la base avant application.
5. Effectuer un test manuel de doublon de pointage et vérifier les noms dans le tableau.

## Limites connues
- Le résultat de compilation et des tests doit être confirmé sur l'environnement de livraison ; il n'est pas déclaré ici comme réussi sans exécution.
- Les tests DAO nécessitant MySQL dépendent de la disponibilité de la base et de la configuration locale.
- Les données de démonstration ne doivent pas être interprétées comme des résultats de production.
