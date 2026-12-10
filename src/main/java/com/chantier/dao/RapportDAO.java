package com.chantier.dao;

import com.chantier.model.ChantierSynthese;
import com.chantier.model.RapportGlobal;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** SQL aggregates used by the global reports screen. */
public class RapportDAO {
    private static final String SITE_FILTER = "(? IS NULL OR LOWER(TRIM(c.etat)) = LOWER(TRIM(?)))";

    public RapportGlobal chargerGlobal(String etat, LocalDate debut, LocalDate fin) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = """
                    SELECT
                      (SELECT COUNT(*) FROM chantier c WHERE %s) AS total_chantiers,
                      (SELECT COUNT(*) FROM chantier c WHERE %s AND LOWER(TRIM(c.etat)) = 'en cours') AS actifs,
                      (SELECT COUNT(*) FROM chantier c WHERE %s AND LOWER(TRIM(c.etat)) IN ('terminé','termine','terminée','terminee')) AS termines,
                      (SELECT COUNT(*) FROM ouvrier) AS ouvriers,
                      (SELECT COUNT(*) FROM materiau) AS materiaux,
                      (SELECT COUNT(*) FROM materiau WHERE seuil_minimum > 0 AND quantite_stock <= seuil_minimum) AS stock_bas,
                      (SELECT COALESCE(SUM(d.montant), 0) FROM depense d JOIN chantier c ON c.id_chantier=d.id_chantier
                        WHERE %s AND (? IS NULL OR d.date_depense >= ?) AND (? IS NULL OR d.date_depense <= ?)) AS depenses,
                      (SELECT COALESCE(SUM(c.budget_previsionnel), 0) FROM chantier c WHERE %s) AS budget
                    """.formatted(SITE_FILTER, SITE_FILTER, SITE_FILTER, SITE_FILTER, SITE_FILTER);
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                int i = 1;
                for (int n = 0; n < 3; n++) i = bindStatus(statement, i, etat);
                i = bindStatus(statement, i, etat);
                if (debut == null) { statement.setNull(i++, java.sql.Types.DATE); statement.setNull(i++, java.sql.Types.DATE); }
                else { statement.setDate(i++, Date.valueOf(debut)); statement.setDate(i++, Date.valueOf(debut)); }
                if (fin == null) { statement.setNull(i++, java.sql.Types.DATE); statement.setNull(i++, java.sql.Types.DATE); }
                else { statement.setDate(i++, Date.valueOf(fin)); statement.setDate(i++, Date.valueOf(fin)); }
                bindStatus(statement, i, etat);
                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) return new RapportGlobal(0, 0, 0, 0, 0, 0, null, null);
                    return new RapportGlobal(rs.getLong("total_chantiers"), rs.getLong("actifs"),
                            rs.getLong("termines"), rs.getLong("ouvriers"), rs.getLong("materiaux"),
                            rs.getLong("stock_bas"), rs.getBigDecimal("depenses"), rs.getBigDecimal("budget"));
                }
            }
        });
    }

    public List<ChantierSynthese> listerSyntheses(String etat, LocalDate debut, LocalDate fin) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = """
                    SELECT c.id_chantier, c.nom, c.etat, COALESCE(c.budget_previsionnel, 0) AS budget,
                      COUNT(DISTINCT CASE WHEN a.date_debut <= CURRENT_DATE AND (a.date_fin IS NULL OR a.date_fin >= CURRENT_DATE)
                        THEN a.id_ouvrier END) AS ouvriers,
                      COALESCE(d.depenses, 0) AS depenses,
                      COALESCE(p.avancement, 0) AS avancement
                    FROM chantier c
                    LEFT JOIN affectation a ON a.id_chantier=c.id_chantier
                    LEFT JOIN (SELECT id_chantier, SUM(montant) AS depenses FROM depense
                      WHERE (? IS NULL OR date_depense >= ?) AND (? IS NULL OR date_depense <= ?) GROUP BY id_chantier) d
                      ON d.id_chantier=c.id_chantier
                    LEFT JOIN (SELECT phases.id_chantier, ROUND(AVG(phases.avancement_phase)) AS avancement FROM
                      (SELECT ph.id_chantier, ph.id_phase, COALESCE(AVG(t.avancement),0) AS avancement_phase
                       FROM phase ph LEFT JOIN tache t ON t.id_phase=ph.id_phase GROUP BY ph.id_chantier, ph.id_phase) phases
                      GROUP BY phases.id_chantier) p ON p.id_chantier=c.id_chantier
                    WHERE %s
                    GROUP BY c.id_chantier, c.nom, c.etat, c.budget_previsionnel, d.depenses, p.avancement
                    ORDER BY c.nom
                    """.formatted(SITE_FILTER);
            List<ChantierSynthese> rows = new ArrayList<>();
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                int i = 1;
                i = bindDate(statement, i, debut);
                i = bindDate(statement, i, fin);
                bindStatus(statement, i, etat);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        var budget = rs.getBigDecimal("budget");
                        var depenses = rs.getBigDecimal("depenses");
                        rows.add(new ChantierSynthese(rs.getInt("id_chantier"), rs.getString("nom"),
                                rs.getString("etat"), rs.getLong("ouvriers"), depenses, budget,
                                budget.subtract(depenses), rs.getDouble("avancement"), 0));
                    }
                }
            }
            return rows;
        });
    }

    private static int bindStatus(PreparedStatement statement, int index, String etat) throws SQLException {
        if (etat == null || etat.isBlank() || "Tous".equalsIgnoreCase(etat)) {
            statement.setNull(index++, java.sql.Types.VARCHAR);
            statement.setNull(index++, java.sql.Types.VARCHAR);
        } else {
            statement.setString(index++, etat);
            statement.setString(index++, etat);
        }
        return index;
    }

    private static int bindDate(PreparedStatement statement, int index, LocalDate date) throws SQLException {
        if (date == null) {
            statement.setNull(index++, java.sql.Types.DATE);
            statement.setNull(index++, java.sql.Types.DATE);
        } else {
            statement.setDate(index++, Date.valueOf(date));
            statement.setDate(index++, Date.valueOf(date));
        }
        return index;
    }
}
