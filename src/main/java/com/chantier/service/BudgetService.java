package com.chantier.service;

import com.chantier.dao.BudgetDAO;
import java.math.BigDecimal;
import java.sql.SQLException;

public class BudgetService {

    private final BudgetDAO dao;

    public BudgetService(BudgetDAO dao) {
        this.dao = dao;
    }

    public java.util.List<BudgetDAO.Option> listChantiers() throws SQLException {
        return dao.listChantiers();
    }

    public java.util.List<BudgetDAO.Option> listCategories() throws SQLException {
        return dao.listCategories();
    }

    public java.util.List<BudgetDAO.Option> listFournisseurs() throws SQLException {
        return dao.listFournisseurs();
    }

    public java.util.List<BudgetDAO.ExpenseRow> rechercher(
            Integer chantier,
            Integer categorie,
            Integer fournisseur,
            java.time.LocalDate dateDebut,
            java.time.LocalDate dateFin,
            BigDecimal montantMin,
            BigDecimal montantMax,
            String motCle) throws SQLException {

        return dao.search(
                chantier, categorie, fournisseur,
                dateDebut, dateFin, montantMin, montantMax, motCle
        );
    }

    public BudgetDAO.FinancialSummary resume(Integer chantier) throws SQLException {
        return dao.summary(chantier);
    }

    public java.util.List<BudgetDAO.ProjectBudget> budgetsParChantier() throws SQLException {
        return dao.budgetsByProject();
    }

    public java.util.List<BudgetDAO.CategoryTotal> totauxParCategorie(Integer chantier)
            throws SQLException {
        return dao.totalsByCategory(chantier);
    }

    public java.util.List<BudgetDAO.MonthlyTotal> totauxMensuels(Integer chantier)
            throws SQLException {
        return dao.monthlyTotals(chantier);
    }

    // Méthodes de calcul
    public static BigDecimal resteBudget(BigDecimal budget, BigDecimal depenses) {
        if (budget == null) budget = BigDecimal.ZERO;
        if (depenses == null) depenses = BigDecimal.ZERO;
        return budget.subtract(depenses);
    }

    public static BigDecimal tauxConsommation(BigDecimal budget, BigDecimal depenses) {
        if (budget == null || budget.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        if (depenses == null) depenses = BigDecimal.ZERO;

        return depenses.multiply(BigDecimal.valueOf(100))
                .divide(budget, 2, java.math.RoundingMode.HALF_UP);
    }

    public static boolean depassement(BigDecimal budget, BigDecimal depenses) {
        if (budget == null) budget = BigDecimal.ZERO;
        if (depenses == null) depenses = BigDecimal.ZERO;
        return depenses.compareTo(budget) > 0;
    }
}