# Plan de tests — Rôle C

| ID | Cas de test | Résultat attendu |
|---|---|---|
| T01 | Ajouter un ouvrier avec données valides | Ouvrier créé |
| T02 | Ajouter un ouvrier sans nom | Refus et message explicite |
| T03 | Taux horaire égal à zéro ou négatif | Refus |
| T04 | Modifier un ouvrier existant | Informations mises à jour |
| T05 | Pointage de 8 heures valide | Pointage accepté |
| T06 | Pointage de 0 ou 25 heures | Refus |
| T07 | Même ouvrier et même date deux fois | Deuxième pointage refusé |
| T08 | Salaire mensuel | Total des heures du mois × taux horaire |
| T09 | Supprimer un ouvrier avec historique | Refus, désactivation conseillée |
| T10 | Affectation avec date de fin avant début | Refus |

Note : les tests manuels sont à effectuer dans l'application. Le stockage mémoire est temporaire.
