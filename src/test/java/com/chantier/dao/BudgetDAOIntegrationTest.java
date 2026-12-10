
package com.chantier.dao;

import com.chantier.service.BudgetService;
import com.chantier.util.DatabaseConnection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BudgetDAOIntegrationTest {

    private Connection connection;
    private BudgetDAO budgetDAO;

    @BeforeEach
    void setUp() throws Exception {
        connection = DatabaseConnection.getInstance().openNewConnection();
        budgetDAO = new BudgetDAO(connection);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }

    @Test
    void testeIntegrationBudgetDAOEtBudgetService() throws Exception {

        // 1. Récupérer les budgets depuis MySQL
        List<BudgetDAO.ProjectBudget> projets =
                budgetDAO.budgetsByProject();

        assertFalse(projets.isEmpty(),
                "La base doit contenir au moins un chantier.");

        // 2. Vérifier les calculs du service
        for (BudgetDAO.ProjectBudget projet : projets) {

            BigDecimal resteCalcule = BudgetService.resteBudget(
                    projet.budget(),
                    projet.depenses()
            );

            assertEquals(
                    0,
                    resteCalcule.compareTo(projet.reste()),
                    "Le reste du budget est incorrect pour : "
                            + projet.chantier()
            );

            boolean depasse = BudgetService.depassement(
                    projet.budget(),
                    projet.depenses()
            );

            assertEquals(
                    projet.reste().signum() < 0,
                    depasse,
                    "La détection du dépassement est incorrecte."
            );
        }
    }

    @Test
    void testeResumeFinancierDepuisMySQL() throws Exception {

        BudgetDAO.FinancialSummary resume = budgetDAO.summary();

        assertNotNull(resume);
        assertNotNull(resume.budgetTotal());
        assertNotNull(resume.depensesTotales());
        assertNotNull(resume.reste());

        BigDecimal resteCalcule = BudgetService.resteBudget(
                resume.budgetTotal(),
                resume.depensesTotales()
        );

        assertEquals(
                0,
                resteCalcule.compareTo(resume.reste()),
                "Le résumé financier ne correspond pas aux calculs du service."
        );

        assertTrue(resume.nombreDepenses() >= 0);
    }

    @Test
    void testeLesStatistiquesParCategorie() throws Exception {

        List<BudgetDAO.CategoryTotal> categories =
                budgetDAO.totalsByCategory(null);

        assertNotNull(categories);

        for (BudgetDAO.CategoryTotal categorie : categories) {
            assertNotNull(categorie.categorie());
            assertNotNull(categorie.total());
            assertTrue(categorie.total().signum() >= 0);
        }
    }

    @Test
    void testeLesDepensesMensuelles() throws Exception {

        List<BudgetDAO.MonthlyTotal> statistiques =
                budgetDAO.monthlyTotals(null);

        assertNotNull(statistiques);

        for (BudgetDAO.MonthlyTotal mois : statistiques) {
            assertNotNull(mois.mois());
            assertNotNull(mois.total());
        }
    }
}
