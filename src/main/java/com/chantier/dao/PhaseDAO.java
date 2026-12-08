package com.chantier.dao;

import com.chantier.model.Phase;
import com.chantier.util.DatabaseConnection;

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
 * <p>Toutes les requêtes utilisent des {@link PreparedStatement} paramétrés
 * et des ressources fermées par try-with-resources.</p>
 */
public class PhaseDAO {

    /** Liste les phases d'un chantier, ordonnées par leur rang dans le planning. */
    public List<Phase> listerParChantier(int idChantier) throws SQLException {
        String sql = """
                SELECT id_phase, id_chantier, nom, ordre, date_debut, date_fin_prevue, etat
                FROM phase
                WHERE id_chantier = ?
                ORDER BY ordre, id_phase
                """;

        List<Phase> resultats = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idChantier);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    resultats.add(map(resultSet));
                }
            }
        }
        return resultats;
    }

    /** Compte les phases rattachées à un chantier (pour les confirmations de cascade). */
    public int compterParChantier(int idChantier) throws SQLException {
        String sql = "SELECT COUNT(*) FROM phase WHERE id_chantier = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idChantier);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    /** Insère une phase et renseigne son identifiant généré sur l'objet fourni. */
    public void ajouter(Phase phase) throws SQLException {
        String sql = """
                INSERT INTO phase (id_chantier, nom, ordre, date_debut, date_fin_prevue, etat)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, phase);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    phase.setIdPhase(keys.getInt(1));
                }
            }
        }
    }
    /** Met à jour une phase existante ; vrai si au moins une ligne a été touchée. */
    public boolean modifier(Phase phase) throws SQLException {
        String sql = """
                UPDATE phase
                SET nom = ?, ordre = ?, date_debut = ?, date_fin_prevue = ?, etat = ?
                WHERE id_phase = ? AND id_chantier = ?
                """;

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, phase.getNom());
            statement.setInt(2, phase.getOrdre());
            setDate(statement, 3, phase.getDateDebut());
            setDate(statement, 4, phase.getDateFinPrevue());
            statement.setString(5, phase.getEtat());
            statement.setInt(6, phase.getIdPhase());
            statement.setInt(7, phase.getIdChantier());
            return statement.executeUpdate() > 0;
        }
    }

    /** Compte les tâches rattachées à une phase (pour les confirmations de cascade). */
    public int compterTaches(int idPhase) throws SQLException {
        String sql = "SELECT COUNT(*) FROM tache WHERE id_phase = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idPhase);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    /** Supprime une phase ; ses tâches sont supprimées en cascade par la base. */
    public boolean supprimer(int idPhase) throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM phase WHERE id_phase = ?")) {
            statement.setInt(1, idPhase);
            return statement.executeUpdate() > 0;
        }
    }

    /** Lie les paramètres d'insertion d'une phase. */
    private void bind(PreparedStatement statement, Phase phase) throws SQLException {
        statement.setInt(1, phase.getIdChantier());
        statement.setString(2, phase.getNom());
        statement.setInt(3, phase.getOrdre());
        setDate(statement, 4, phase.getDateDebut());
        setDate(statement, 5, phase.getDateFinPrevue());
        statement.setString(6, phase.getEtat());
    }

    /** Lie une date nullable, ou NULL SQL si absente. */
    private void setDate(PreparedStatement statement, int index, LocalDate date)
            throws SQLException {
        if (date == null) {
            statement.setNull(index, Types.DATE);
        } else {
            statement.setDate(index, java.sql.Date.valueOf(date));
        }
    }

    /** Convertit une ligne du résultat en objet {@link Phase}. */
    private Phase map(ResultSet resultSet) throws SQLException {
        java.sql.Date debut = resultSet.getDate("date_debut");
        java.sql.Date fin = resultSet.getDate("date_fin_prevue");
        return new Phase(
                resultSet.getInt("id_phase"),
                resultSet.getInt("id_chantier"),
                resultSet.getString("nom"),
                resultSet.getInt("ordre"),
                debut == null ? null : debut.toLocalDate(),
                fin == null ? null : fin.toLocalDate(),
                resultSet.getString("etat"));
    }
}

