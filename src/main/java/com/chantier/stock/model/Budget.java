package com.chantier.stock.model;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
/** Objet calculé à partir de chantier.budget_previsionnel et de depense.montant. Pas de table Budget. */
public record Budget(BigDecimal prevu, BigDecimal depenses) {
    public Budget {
        Objects.requireNonNull(prevu); Objects.requireNonNull(depenses);
        if (prevu.signum() < 0 || depenses.signum() < 0)
            throw new IllegalArgumentException("Budget et dépenses non négatifs requis.");
    }
    public BigDecimal restant() { return prevu.subtract(depenses); }
    public boolean depasse() { return restant().signum() < 0; }
    public BigDecimal tauxConsomme() {
        if (prevu.signum() == 0) return BigDecimal.ZERO;
        return depenses.multiply(BigDecimal.valueOf(100)).divide(prevu, 2, RoundingMode.HALF_UP);
    }
}
