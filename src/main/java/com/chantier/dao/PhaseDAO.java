package com.chantier.dao;

import com.chantier.model.Phase;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Accès JDBC aux phases d'un chantier.
 *
 * <p>Les requêtes utilisent des paramètres préparés et ferment leurs
 * ressources avec try-with-resources.</p>
 */
public class PhaseDAO {

    public List<Phase> listerParChantier(int idChantier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = "SELECT id_phase,id_chantier,nom,ordre,date_debut,date_fin_prevue,etat "
                    + "FROM phase WHERE id_chantier=? ORDER BY ordre,id_phase";
            List<Phase> result = new ArrayList<>();
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, idChantier);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        result.add(map(resultSet));
                    }
                }
            }
            return result;
        });
    }

    public int compterParChantier(int idChantier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> compter("SELECT COUNT(*) FROM phase WHERE id_chantier=?", idChantier));
    }

    public void ajouter(Phase phase) throws DatabaseException {
        SqlExceptionHandler.run(() -> {
            String sql = "INSERT INTO phase(id_chantier,nom,ordre,date_debut,date_fin_prevue,etat) "
                    + "VALUES(?,?,?,?,?,?)";
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                bind(statement, phase);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        phase.setIdPhase(keys.getInt(1));
                    }
                }
            }
        });
    }

    public boolean modifier(Phase phase) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = "UPDATE phase SET nom=?,ordre=?,date_debut=?,date_fin_prevue=?,etat=? "
                    + "WHERE id_phase=? AND id_chantier=?";
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, phase.getNom());
                statement.setInt(2, phase.getOrdre());
                date(statement, 3, phase.getDateDebut());
                date(statement, 4, phase.getDateFinPrevue());
                statement.setString(5, phase.getEtat());
                statement.setInt(6, phase.getIdPhase());
                statement.setInt(7, phase.getIdChantier());
                return statement.executeUpdate() > 0;
            }
        });
    }

    public int compterTaches(int idPhase) throws DatabaseException {
        return SqlExceptionHandler.call(() -> compter("SELECT COUNT(*) FROM tache WHERE id_phase=?", idPhase));
    }

    public boolean supprimer(int idPhase) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement("DELETE FROM phase WHERE id_phase=?")) {
                statement.setInt(1, idPhase);
                return statement.executeUpdate() > 0;
            }
        });
    }

    private int compter(String sql, int id) throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    /** Lie les paramètres d'insertion d'une phase. */
    private void bind(PreparedStatement statement, Phase phase) throws SQLException {
        statement.setInt(1, phase.getIdChantier());
        statement.setString(2, phase.getNom());
        statement.setInt(3, phase.getOrdre());
        date(statement, 4, phase.getDateDebut());
        date(statement, 5, phase.getDateFinPrevue());
        statement.setString(6, phase.getEtat());
    }

    private void date(PreparedStatement statement, int index, LocalDate value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.DATE);
        } else {
            statement.setDate(index, java.sql.Date.valueOf(value));
        }
    }

    private Phase map(ResultSet resultSet) throws SQLException {
        java.sql.Date startDate = resultSet.getDate("date_debut");
        java.sql.Date endDate = resultSet.getDate("date_fin_prevue");
        return new Phase(
                resultSet.getInt("id_phase"),
                resultSet.getInt("id_chantier"),
                resultSet.getString("nom"),
                resultSet.getInt("ordre"),
                startDate == null ? null : startDate.toLocalDate(),
                endDate == null ? null : endDate.toLocalDate(),
                resultSet.getString("etat"));
    }
}

