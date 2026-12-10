
package com.chantier.dao;

import com.chantier.util.DatabaseConnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BudgetDAOTest {

    private Connection connection;
    private BudgetDAO budgetDAO;

    @BeforeEach
    void setUp() throws SQLException {
        connection = DatabaseConnection.getInstance().openNewConnection();
        budgetDAO = new BudgetDAO(connection);
    }

    @AfterEach
    void tearDown() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }

    @Test
    void rechercheSansFiltresRetourneUneListe() throws SQLException {
        List<BudgetDAO.ExpenseRow> result = budgetDAO.search(
                null, null, null,
                null, null,
                null, null,
                null
        );

        assertNotNull(result);

        for (BudgetDAO.ExpenseRow expense : result) {
            assertNotNull(expense);
            assertNotNull(expense.libelle());
            assertNotNull(expense.montant());
        }
    }

    @Test
    void rechercheAvecTexteInexistantRetourneUneListeVide()
            throws SQLException {

        String texteInexistant = "TEST_" + UUID.randomUUID();

        List<BudgetDAO.ExpenseRow> result = budgetDAO.search(
                null, null, null,
                null, null,
                null, null,
                texteInexistant
        );

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void rechercheAvecBornesMontantIncompatiblesRetourneVide()
            throws SQLException {

        List<BudgetDAO.ExpenseRow> result = budgetDAO.search(
                null, null, null,
                null, null,
                new BigDecimal("999999999999"),
                new BigDecimal("0"),
                null
        );

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }
}
