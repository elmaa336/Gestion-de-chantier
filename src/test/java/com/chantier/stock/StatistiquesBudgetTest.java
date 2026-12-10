package com.chantier.stock;

import com.chantier.stock.model.Budget;
import com.chantier.stock.model.Depense;
import com.chantier.stock.service.StatistiquesStockBudget;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class StatistiquesBudgetTest {
    private Depense depense(int id, int categorie, String montant, int annee, int mois) {
        return new Depense(id, 1, categorie, null, 1, "Dépense " + id,
                new BigDecimal(montant), LocalDate.of(annee, mois, 8), null);
    }

    @Test void cumuleLesMontantsParCategorie() {
        var sommes = StatistiquesStockBudget.depensesParCategorie(List.of(
                depense(1, 1, "100.50", 2026, 11), depense(2, 1, "20.25", 2026, 12),
                depense(3, 2, "99", 2026, 12)), Map.of(1, "Matériaux", 2, "Transport"));
        assertEquals(2, sommes.size());
        assertEquals("Matériaux", sommes.get(0).libelle());
        assertEquals(0, new BigDecimal("120.75").compareTo(sommes.get(0).montant()));
        assertEquals(0, new BigDecimal("99").compareTo(sommes.get(1).montant()));
    }

    @Test void trieLesMoisEtRespecteLaLimite() {
        var mois = StatistiquesStockBudget.depensesParMois(List.of(
                depense(1, 1, "20", 2026, 10), depense(2, 1, "30", 2026, 12),
                depense(3, 2, "40", 2026, 11), depense(4, 2, "10", 2026, 12)), 2);
        assertEquals(2, mois.size());
        assertEquals(YearMonth.of(2026, 11), mois.get(0).mois());
        assertEquals(YearMonth.of(2026, 12), mois.get(1).mois());
        assertEquals(0, new BigDecimal("40").compareTo(mois.get(1).montant()));
    }

    @Test void budgetDepasseCalculeLePourcentage() {
        Budget budget = new Budget(new BigDecimal("200"), new BigDecimal("250"));
        assertTrue(budget.depasse());
        assertEquals(0, new BigDecimal("125").compareTo(budget.tauxConsomme()));
        assertEquals(0, new BigDecimal("-50").compareTo(budget.restant()));
    }

    @Test void statistiquesVidesEtLimiteInvalide() {
        assertTrue(StatistiquesStockBudget.depensesParCategorie(List.of(), Map.of()).isEmpty());
        assertTrue(StatistiquesStockBudget.depensesParMois(List.of(), 6).isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> StatistiquesStockBudget.depensesParMois(List.of(), 0));
    }
}
