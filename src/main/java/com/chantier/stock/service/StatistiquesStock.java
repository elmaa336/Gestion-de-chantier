package com.chantier.stock.service;

import com.chantier.stock.model.Materiau;
import java.math.BigDecimal;
import java.util.List;

/** Calculs de valorisation indépendants de JavaFX et de MySQL. */
public final class StatistiquesStock {
    private StatistiquesStock() {}
    public static BigDecimal valeur(Materiau m) {
        return m.quantiteStock().multiply(m.prixUnitaire());
    }
    public static BigDecimal valeurTotale(List<Materiau> materiaux) {
        return materiaux.stream().map(StatistiquesStock::valeur).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    public static long nombreFaibles(List<Materiau> materiaux) {
        return materiaux.stream().filter(Materiau::sousSeuil).count();
    }
}
