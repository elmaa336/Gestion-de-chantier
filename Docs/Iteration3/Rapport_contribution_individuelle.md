# Rapport de contribution individuelle — Itération 3

**Projet :** Application de bureau pour la gestion de chantier  
**Module suivi :** Dépenses et suivi budgétaire, avec corrections de cohérence du pointage.

## Travaux réalisés / intégrés dans le projet
- Exploitation du budget prévisionnel au niveau du chantier et calcul du réalisé, du solde et du taux de consommation.
- Mise en place du filtrage multicritère et des indicateurs budgétaires via DAO et service.
- Présentation des dépenses par catégorie et par mois, comparaison budget/réalisé par chantier et export CSV.
- Vérification de la règle métier : un dépassement budgétaire doit rester visible même lorsque le taux dépasse 100 %.
- Correction du tableau de pointage pour présenter les noms de l'ouvrier et du chantier plutôt que leurs seuls identifiants.
- Ajout d'un contrôle DAO empêchant un pointage en double pour le même ouvrier, chantier et date.

## Fichiers / zones concernés
- `src/main/java/com/chantier/dao/BudgetDAO.java`
- `src/main/java/com/chantier/service/BudgetService.java`
- `src/main/java/com/chantier/controller/BudgetController.java`
- `src/main/java/com/chantier/controller/DepenseController.java`
- `src/main/java/com/chantier/model/Pointage.java`
- `src/main/java/com/chantier/dao/PointageDAO.java`
- `src/main/java/com/chantier/controller/PointageController.java`
- `src/main/resources/com/chantier/view/fxml/` (vues associées, selon l'arborescence du projet)

## Résultats et preuves à joindre
Joindre les captures d'écran des vues Budget/Dépenses/Pointages, le résultat réel de `mvn clean test`, ainsi qu'une capture de l'export CSV. Ne pas inscrire « BUILD SUCCESS » avant d'avoir exécuté la commande sur l'environnement de livraison.

## Difficultés et limites
Le budget par catégorie n'est pas disponible dans le schéma actuel. Le rapport conserve donc la comparaison budgétaire au niveau du chantier. Les tests d'intégration MySQL doivent être exécutés avec la base et les identifiants locaux configurés.
