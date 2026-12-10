package com.chantier.model;

import java.math.BigDecimal;

/** Aggregate indicators shown on the reports screen. */
public record RapportGlobal(long totalChantiers, long chantiersActifs, long chantiersTermines,
                            long totalOuvriers, long totalMateriaux, long materiauxStockBas,
                            BigDecimal totalDepenses, BigDecimal budgetTotal) {
    public RapportGlobal {
        totalDepenses = totalDepenses == null ? BigDecimal.ZERO : totalDepenses;
        budgetTotal = budgetTotal == null ? BigDecimal.ZERO : budgetTotal;
    }
}
