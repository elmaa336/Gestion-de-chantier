package com.chantier.stock.service;

import com.chantier.stock.model.Depense;
import com.chantier.stock.model.Materiau;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Calculs de statistiques du module Stock/Budget, indépendants de JavaFX et de MySQL. */
public final class StatistiquesStockBudget {
    private StatistiquesStockBudget() {}

    public record ValeurMateriau(String nom, String unite, BigDecimal valeur) {}
    public record SyntheseStock(int totalMateriaux, int stockNormal, int sousSeuil,
                                BigDecimal valeurTotale, List<ValeurMateriau> topValeurs) {}
    public record MontantCategorie(int idCategorie, String libelle, BigDecimal montant) {}
    public record MontantMois(YearMonth mois, BigDecimal montant) {}

    /** Quantités d'unités différentes : la comparaison du graphique se fait en DH, pas en unités. */
    public static SyntheseStock calculerStock(List<Materiau> materiaux) {
        Objects.requireNonNull(materiaux, "materiaux");
        BigDecimal valeurTotale = BigDecimal.ZERO;
        int sousSeuil = 0;
        List<ValeurMateriau> valeurs = new ArrayList<>();
        for (Materiau materiau : materiaux) {
            Objects.requireNonNull(materiau, "Un matériau ne doit pas être null");
            if (materiau.sousSeuil()) sousSeuil++;
            BigDecimal valeur = materiau.quantiteStock().multiply(materiau.prixUnitaire());
            valeurTotale = valeurTotale.add(valeur);
            if (valeur.signum() > 0) {
                valeurs.add(new ValeurMateriau(materiau.nom(), materiau.unite(), valeur));
            }
        }
        valeurs.sort(Comparator.comparing(ValeurMateriau::valeur).reversed()
                .thenComparing(ValeurMateriau::nom));
        return new SyntheseStock(materiaux.size(), materiaux.size() - sousSeuil, sousSeuil,
                valeurTotale, List.copyOf(valeurs.subList(0, Math.min(8, valeurs.size()))));
    }

    /** Totaux réellement enregistrés, regroupés par catégorie du chantier affiché. */
    public static List<MontantCategorie> depensesParCategorie(List<Depense> depenses,
                                                               Map<Integer, String> nomsCategories) {
        Objects.requireNonNull(depenses, "depenses");
        Objects.requireNonNull(nomsCategories, "nomsCategories");
        Map<Integer, BigDecimal> totaux = new HashMap<>();
        for (Depense depense : depenses) {
            Objects.requireNonNull(depense, "Une dépense ne doit pas être null");
            totaux.merge(depense.idCategorie(), depense.montant(), BigDecimal::add);
        }
        return totaux.entrySet().stream()
                .map(e -> new MontantCategorie(e.getKey(),
                        nomsCategories.getOrDefault(e.getKey(), "Catégorie " + e.getKey()), e.getValue()))
                .sorted(Comparator.comparing(MontantCategorie::montant).reversed()
                        .thenComparing(MontantCategorie::libelle))
                .toList();
    }

    /** Les derniers mois ayant des dépenses, triés dans l'ordre chronologique. */
    public static List<MontantMois> depensesParMois(List<Depense> depenses, int limite) {
        Objects.requireNonNull(depenses, "depenses");
        if (limite <= 0) throw new IllegalArgumentException("La limite doit être positive.");
        Map<YearMonth, BigDecimal> totaux = new TreeMap<>();
        for (Depense depense : depenses) {
            Objects.requireNonNull(depense, "Une dépense ne doit pas être null");
            totaux.merge(YearMonth.from(depense.date()), depense.montant(), BigDecimal::add);
        }
        List<MontantMois> tous = totaux.entrySet().stream()
                .map(e -> new MontantMois(e.getKey(), e.getValue())).toList();
        return List.copyOf(tous.subList(Math.max(0, tous.size() - limite), tous.size()));
    }
}
