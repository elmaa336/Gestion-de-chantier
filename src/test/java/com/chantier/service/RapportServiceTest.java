package com.chantier.service;

import com.chantier.dao.RapportDAO;
import com.chantier.model.ChantierSynthese;
import com.chantier.model.RapportGlobal;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RapportServiceTest {
    @Test
    void normalizesNullTotalsAndCalculatesRemainingBudget() throws Exception {
        RapportDAO dao = new RapportDAO() {
            @Override public RapportGlobal chargerGlobal(String etat, LocalDate debut, LocalDate fin) {
                return new RapportGlobal(1, 1, 0, 3, 2, 1, null, null);
            }
            @Override public List<ChantierSynthese> listerSyntheses(String etat, LocalDate debut, LocalDate fin) {
                return List.of(new ChantierSynthese(7, "École", "En cours", 2,
                        new BigDecimal("30.00"), new BigDecimal("100.00"), BigDecimal.ZERO, 45, 0));
            }
        };

        var report = new RapportService(dao).charger(" Tous ", null, null);

        assertEquals(BigDecimal.ZERO, report.global().totalDepenses());
        assertEquals(BigDecimal.ZERO, report.global().budgetTotal());
        assertEquals(new BigDecimal("70.00"), report.chantiers().getFirst().budgetRestant());
        assertEquals(30, report.chantiers().getFirst().budgetConsommePourcentage());
    }

    @Test
    void budgetPercentageHandlesZeroAndNullSafely() {
        assertEquals(0, RapportService.calculerPourcentageBudget(BigDecimal.TEN, BigDecimal.ZERO));
        assertEquals(0, RapportService.calculerPourcentageBudget(null, null));
        assertEquals(25, RapportService.calculerPourcentageBudget(
                new BigDecimal("25"), new BigDecimal("100")));
    }

    @Test
    void rejectsReversedDateRangeBeforeQuerying() {
        RapportService service = new RapportService(new RapportDAO());
        assertThrows(IllegalArgumentException.class, () -> service.charger(
                null, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 9)));
    }
}
