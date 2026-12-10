package com.chantier.service;

import com.chantier.dao.RapportDAO;
import com.chantier.model.ChantierSynthese;
import com.chantier.model.RapportGlobal;
import com.chantier.util.DatabaseException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Validates report filters and normalizes DAO aggregates for the UI. */
public class RapportService {
    private final RapportDAO rapportDAO;

    public RapportService() { this(new RapportDAO()); }

    public RapportService(RapportDAO rapportDAO) {
        this.rapportDAO = Objects.requireNonNull(rapportDAO, "rapportDAO");
    }

    public Synthese charger(String etat, LocalDate debut, LocalDate fin) throws DatabaseException {
        if (debut != null && fin != null && debut.isAfter(fin)) {
            throw new IllegalArgumentException("La date de début doit précéder la date de fin.");
        }
        String filtre = etat == null || etat.isBlank() || "Tous".equalsIgnoreCase(etat) ? null : etat.trim();
        RapportGlobal raw = rapportDAO.chargerGlobal(filtre, debut, fin);
        RapportGlobal global = new RapportGlobal(raw.totalChantiers(), raw.chantiersActifs(), raw.chantiersTermines(),
                raw.totalOuvriers(), raw.totalMateriaux(), raw.materiauxStockBas(), safe(raw.totalDepenses()), safe(raw.budgetTotal()));
        List<ChantierSynthese> sites = rapportDAO.listerSyntheses(filtre, debut, fin).stream().map(site -> {
            BigDecimal budget = safe(site.budget());
            BigDecimal depenses = safe(site.depenses());
            return new ChantierSynthese(site.idChantier(), site.nom(), site.etat(), site.ouvriersAffectes(),
                    depenses, budget, budget.subtract(depenses), clamp(site.avancement()),
                    calculerPourcentageBudget(depenses, budget));
        }).toList();
        return new Synthese(global, sites);
    }

    public static double calculerPourcentageBudget(BigDecimal depenses, BigDecimal budget) {
        BigDecimal base = safe(budget);
        if (base.signum() == 0) return 0;
        return safe(depenses).multiply(BigDecimal.valueOf(100))
                .divide(base, 2, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    private static BigDecimal safe(BigDecimal amount) { return amount == null ? BigDecimal.ZERO : amount; }
    private static double clamp(double value) { return Math.max(0, Math.min(100, value)); }

    public record Synthese(RapportGlobal global, List<ChantierSynthese> chantiers) {
        public Synthese { chantiers = List.copyOf(chantiers); }
    }
}
