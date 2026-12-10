package com.chantier.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Requêtes de consultation et d'analyse financière du module Budget. */
public class BudgetDAO {
    private final Connection connection;

    public BudgetDAO(Connection connection) {
        this.connection = connection;
    }

    public record Option(int id, String label) {
        @Override public String toString() { return label; }
    }
    public record ExpenseRow(int id, String chantier, String categorie, String fournisseur,
                             String libelle, BigDecimal montant, LocalDate date, String facture) {}
    public record CategoryTotal(String categorie, BigDecimal total) {}
    public record ProjectBudget(int idChantier, String chantier, BigDecimal budget,
                                BigDecimal depenses, BigDecimal reste) {}
    public record MonthlyTotal(String mois, BigDecimal total) {}
    public record FinancialSummary(BigDecimal budgetTotal, BigDecimal depensesTotales,
                                   BigDecimal reste, long nombreDepenses) {}

    public List<Option> listChantiers() throws SQLException {
        return listOptions("SELECT id_chantier, nom FROM chantier ORDER BY nom", "id_chantier");
    }
    public List<Option> listCategories() throws SQLException {
        return listOptions("SELECT id_categorie, libelle FROM categorie_depense ORDER BY libelle", "id_categorie");
    }
    public List<Option> listFournisseurs() throws SQLException {
        return listOptions("SELECT id_fournisseur, nom FROM fournisseur ORDER BY nom", "id_fournisseur");
    }
    private List<Option> listOptions(String sql, String idColumn) throws SQLException {
        List<Option> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(new Option(rs.getInt(idColumn), rs.getString(2)));
        }
        return result;
    }

    public List<ExpenseRow> search(Integer chantier, Integer categorie, Integer fournisseur,
                                   LocalDate dateFrom, LocalDate dateTo,
                                   BigDecimal amountFrom, BigDecimal amountTo,
                                   String text) throws SQLException {
        StringBuilder sql = new StringBuilder("""
            SELECT d.id_depense, c.nom AS chantier, cat.libelle AS categorie,
                   COALESCE(f.nom, '—') AS fournisseur, d.libelle, d.montant,
                   d.date_depense, COALESCE(d.ref_facture, '') AS ref_facture
            FROM depense d
            JOIN chantier c ON c.id_chantier = d.id_chantier
            JOIN categorie_depense cat ON cat.id_categorie = d.id_categorie
            LEFT JOIN fournisseur f ON f.id_fournisseur = d.id_fournisseur
            WHERE 1=1
            """);
        List<Object> params = new ArrayList<>();
        addFilter(sql, params, " AND d.id_chantier = ?", chantier);
        addFilter(sql, params, " AND d.id_categorie = ?", categorie);
        addFilter(sql, params, " AND d.id_fournisseur = ?", fournisseur);
        addFilter(sql, params, " AND d.date_depense >= ?", dateFrom == null ? null : Date.valueOf(dateFrom));
        addFilter(sql, params, " AND d.date_depense <= ?", dateTo == null ? null : Date.valueOf(dateTo));
        addFilter(sql, params, " AND d.montant >= ?", amountFrom);
        addFilter(sql, params, " AND d.montant <= ?", amountTo);
        if (text != null && !text.isBlank()) {
            sql.append(" AND (d.libelle LIKE ? OR d.ref_facture LIKE ? OR c.nom LIKE ? OR f.nom LIKE ?)");
            String like = "%" + text.trim() + "%";
            params.add(like); params.add(like); params.add(like); params.add(like);
        }
        sql.append(" ORDER BY d.date_depense DESC, d.id_depense DESC");
        List<ExpenseRow> rows = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql.toString())) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date date = rs.getDate("date_depense");
                    rows.add(new ExpenseRow(rs.getInt("id_depense"), rs.getString("chantier"),
                            rs.getString("categorie"), rs.getString("fournisseur"), rs.getString("libelle"),
                            rs.getBigDecimal("montant"), date == null ? null : date.toLocalDate(),
                            rs.getString("ref_facture")));
                }
            }
        }
        return rows;
    }

    private static void addFilter(StringBuilder sql, List<Object> params, String clause, Object value) {
        if (value != null) { sql.append(clause); params.add(value); }
    }
    private static void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object value = params.get(i);
            if (value instanceof Integer v) ps.setInt(i + 1, v);
            else if (value instanceof BigDecimal v) ps.setBigDecimal(i + 1, v);
            else if (value instanceof Date v) ps.setDate(i + 1, v);
            else ps.setObject(i + 1, value);
        }
    }

    public List<CategoryTotal> totalsByCategory(Integer chantier) throws SQLException {
        String sql = "SELECT cat.libelle, COALESCE(SUM(d.montant),0) total FROM categorie_depense cat " +
                "LEFT JOIN depense d ON d.id_categorie=cat.id_categorie " +
                (chantier == null ? "" : "AND d.id_chantier=? ") +
                "GROUP BY cat.id_categorie, cat.libelle ORDER BY total DESC";
        List<CategoryTotal> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            if (chantier != null) ps.setInt(1, chantier);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(new CategoryTotal(rs.getString(1), rs.getBigDecimal(2)));
            }
        }
        return result;
    }

    public List<ProjectBudget> budgetsByProject() throws SQLException {
        String sql = """
            SELECT c.id_chantier, c.nom, COALESCE(c.budget_previsionnel,0) budget,
                   COALESCE(SUM(d.montant),0) depenses,
                   COALESCE(c.budget_previsionnel,0)-COALESCE(SUM(d.montant),0) reste
            FROM chantier c LEFT JOIN depense d ON d.id_chantier=c.id_chantier
            GROUP BY c.id_chantier,c.nom,c.budget_previsionnel ORDER BY c.nom
            """;
        List<ProjectBudget> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(new ProjectBudget(rs.getInt("id_chantier"), rs.getString("nom"),
                    rs.getBigDecimal("budget"), rs.getBigDecimal("depenses"), rs.getBigDecimal("reste")));
        }
        return result;
    }

    public List<MonthlyTotal> monthlyTotals(Integer chantier) throws SQLException {
        String sql = "SELECT DATE_FORMAT(date_depense,'%Y-%m') mois, SUM(montant) total FROM depense " +
                (chantier == null ? "" : "WHERE id_chantier=? ") +
                "GROUP BY DATE_FORMAT(date_depense,'%Y-%m') ORDER BY mois";
        List<MonthlyTotal> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            if (chantier != null) ps.setInt(1, chantier);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(new MonthlyTotal(rs.getString("mois"), rs.getBigDecimal("total")));
            }
        }
        return result;
    }

    public FinancialSummary summary() throws SQLException {
        return summary(null);
    }

    /** Résumé financier global ou limité à un chantier sélectionné. */
    public FinancialSummary summary(Integer chantier) throws SQLException {
        String sql = chantier == null
                ? "SELECT (SELECT COALESCE(SUM(budget_previsionnel),0) FROM chantier) budget_total, " +
                  "(SELECT COALESCE(SUM(montant),0) FROM depense) depenses_total, " +
                  "(SELECT COUNT(*) FROM depense) nombre"
                : "SELECT (SELECT COALESCE(budget_previsionnel,0) FROM chantier WHERE id_chantier=?) budget_total, " +
                  "(SELECT COALESCE(SUM(montant),0) FROM depense WHERE id_chantier=?) depenses_total, " +
                  "(SELECT COUNT(*) FROM depense WHERE id_chantier=?) nombre";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            if (chantier != null) {
                ps.setInt(1, chantier);
                ps.setInt(2, chantier);
                ps.setInt(3, chantier);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Impossible de calculer le résumé financier.");
                BigDecimal budget = rs.getBigDecimal("budget_total");
                BigDecimal expenses = rs.getBigDecimal("depenses_total");
                return new FinancialSummary(budget, expenses, budget.subtract(expenses), rs.getLong("nombre"));
            }
        }
    }
}
