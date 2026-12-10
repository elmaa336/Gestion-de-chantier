package com.chantier.stock.model;
import java.math.BigDecimal;
import java.util.Objects;
public record Materiau(int id, String nom, String unite, BigDecimal quantiteStock,
                       BigDecimal seuilMinimum, BigDecimal prixUnitaire) {
    public Materiau {
        if (nom == null || nom.isBlank()) throw new IllegalArgumentException("Nom du matériau obligatoire.");
        if (unite == null || unite.isBlank()) throw new IllegalArgumentException("Unité obligatoire.");
        Objects.requireNonNull(quantiteStock, "quantiteStock");
        Objects.requireNonNull(seuilMinimum, "seuilMinimum");
        Objects.requireNonNull(prixUnitaire, "prixUnitaire");
        if (quantiteStock.signum() < 0 || seuilMinimum.signum() < 0 || prixUnitaire.signum() < 0)
            throw new IllegalArgumentException("Stock, seuil et prix ne doivent pas être négatifs.");
    }
    public boolean sousSeuil() { return quantiteStock.compareTo(seuilMinimum) <= 0; }
    @Override public String toString() { return nom + " (" + quantiteStock + " " + unite + ")"; }
}
