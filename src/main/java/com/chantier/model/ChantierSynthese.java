package com.chantier.model;

import java.math.BigDecimal;

/** Financial and operational summary for one construction site. */
public record ChantierSynthese(int idChantier, String nom, String etat, long ouvriersAffectes,
                               BigDecimal depenses, BigDecimal budget, BigDecimal budgetRestant,
                               double avancement, double budgetConsommePourcentage) {
    public ChantierSynthese {
        depenses = depenses == null ? BigDecimal.ZERO : depenses;
        budget = budget == null ? BigDecimal.ZERO : budget;
        budgetRestant = budgetRestant == null ? BigDecimal.ZERO : budgetRestant;
        avancement = Math.max(0, Math.min(100, avancement));
        budgetConsommePourcentage = Math.max(0, budgetConsommePourcentage);
    }
}
