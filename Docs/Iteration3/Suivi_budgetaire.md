# Module de suivi budgétaire – Itération 3

## Objectif
Centraliser le suivi des dépenses et comparer le budget prévisionnel aux dépenses réellement enregistrées pour chaque chantier.

## Fonctionnalités livrées dans le module
- Indicateurs financiers : budget prévisionnel, dépenses réelles, solde et nombre de dépenses.
- Recherche multicritère : chantier, catégorie, fournisseur, période, intervalle de montant et mot-clé.
- Graphiques : dépenses réelles par catégorie, évolution mensuelle et comparaison budget/dépenses par chantier.
- Rapport financier par chantier dans un tableau.
- Export CSV du rapport et des lignes de dépenses filtrées, avec référence de facture.
- Requêtes paramétrées (`PreparedStatement`) et validation des dates et montants.

## Règles de calcul
- Dépenses réelles = somme des montants de la table `depense`.
- Budget prévisionnel = valeur `chantier.budget_previsionnel`.
- Solde = budget prévisionnel − dépenses réelles.
- Dépassement budgétaire lorsque le solde est négatif.
- Taux de consommation = dépenses réelles / budget prévisionnel × 100. Si le budget est nul ou absent, le taux est défini à zéro pour éviter une division par zéro.

## Limite fonctionnelle connue
Le schéma fourni contient un budget prévisionnel par chantier, mais ne définit pas de budget prévisionnel par catégorie. Le graphique par catégorie présente donc uniquement les dépenses réelles. Il ne faut pas interpréter ce graphique comme une comparaison budget/dépenses par catégorie.

## Fichiers principaux
- `controller/BudgetController.java` : orchestration JavaFX, filtres, indicateurs, graphiques et export.
- `dao/BudgetDAO.java` : accès SQL et agrégations financières.
- `service/BudgetService.java` : règles de calcul indépendantes de l'interface et de la base.
- `view/fxml/BudgetView.fxml` : interface du module.
- `test/.../BudgetServiceTest.java` : tests unitaires des calculs financiers.

## Vérifications à effectuer sur le poste de développement
1. Configurer la connexion MySQL localement dans `src/main/resources/db.properties` (ne pas publier ce fichier ni son mot de passe).
2. Vérifier que le schéma `gestion_de_chantier` contient les tables `chantier`, `depense`, `categorie_depense` et `fournisseur` avec les colonnes utilisées par le DAO.
3. Exécuter `mvn clean test`.
4. Exécuter `mvn javafx:run`, ouvrir le suivi budgétaire, tester les filtres, actualiser les données et exporter un CSV.

> Les tests d'intégration qui nécessitent MySQL dépendent de la configuration locale de la base de données.
