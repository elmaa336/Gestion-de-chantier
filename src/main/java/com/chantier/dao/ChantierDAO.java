package com.chantier.dao;

import com.chantier.model.Chantier;
import com.chantier.util.DatabaseException;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.SqlExceptionHandler;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class ChantierDAO {

    public int ajouter(Chantier chantier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        String sql = "INSERT INTO chantier (nom, client, adresse, budget_previsionnel, etat, date_debut, date_fin_prevue, id_chef, id_conducteur) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, chantier.getNom());
            statement.setString(2, chantier.getClient());
            statement.setString(3, chantier.getAdresse());
            statement.setBigDecimal(4, chantier.getBudgetPrevisionnel() != null ? chantier.getBudgetPrevisionnel() : BigDecimal.ZERO);
            statement.setString(5, chantier.getEtat() != null ? chantier.getEtat() : "En cours");

            if (chantier.getDateDebut() != null) {
                statement.setDate(6, Date.valueOf(chantier.getDateDebut()));
            } else {
                statement.setNull(6, Types.DATE);
            }

            if (chantier.getDateFinPrevue() != null) {
                statement.setDate(7, Date.valueOf(chantier.getDateFinPrevue()));
            } else {
                statement.setNull(7, Types.DATE);
            }

            if (chantier.getIdChef() != null) {
                statement.setInt(8, chantier.getIdChef());
            } else {
                statement.setNull(8, Types.INTEGER);
            }

            if (chantier.getIdConducteur() != null) {
                statement.setInt(9, chantier.getIdConducteur());
            } else {
                statement.setNull(9, Types.INTEGER);
            }

            int affectedRows = statement.executeUpdate();
            if (affectedRows == 0) {
                throw new DatabaseException("La création du chantier a échoué, aucune ligne ajoutée.");
            }

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    int id = generatedKeys.getInt(1);
                    chantier.setIdChantier(id);
                    return id;
                } else {
                    throw new DatabaseException("La création du chantier a échoué, aucun ID généré.");
                }
            }
        }
        });
    }

    public boolean modifier(Chantier chantier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        String sql = "UPDATE chantier SET nom = ?, client = ?, adresse = ?, budget_previsionnel = ?, "
                   + "etat = ?, date_debut = ?, date_fin_prevue = ?, id_chef = ?, id_conducteur = ? "
                   + "WHERE id_chantier = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, chantier.getNom());
            statement.setString(2, chantier.getClient());
            statement.setString(3, chantier.getAdresse());
            statement.setBigDecimal(4, chantier.getBudgetPrevisionnel() != null ? chantier.getBudgetPrevisionnel() : BigDecimal.ZERO);
            statement.setString(5, chantier.getEtat());

            if (chantier.getDateDebut() != null) {
                statement.setDate(6, Date.valueOf(chantier.getDateDebut()));
            } else {
                statement.setNull(6, Types.DATE);
            }

            if (chantier.getDateFinPrevue() != null) {
                statement.setDate(7, Date.valueOf(chantier.getDateFinPrevue()));
            } else {
                statement.setNull(7, Types.DATE);
            }

            if (chantier.getIdChef() != null) {
                statement.setInt(8, chantier.getIdChef());
            } else {
                statement.setNull(8, Types.INTEGER);
            }

            if (chantier.getIdConducteur() != null) {
                statement.setInt(9, chantier.getIdConducteur());
            } else {
                statement.setNull(9, Types.INTEGER);
            }

            statement.setInt(10, chantier.getIdChantier());

            return statement.executeUpdate() > 0;
        }
        });
    }

    public boolean supprimer(int idChantier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        String sql = "DELETE FROM chantier WHERE id_chantier = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, idChantier);
            return statement.executeUpdate() > 0;
        }
        });
    }

    public Chantier trouverParId(int idChantier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        String sql = "SELECT * FROM chantier WHERE id_chantier = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, idChantier);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapResultSet(rs);
                }
            }
        }
        return null;
        });
    }

    public List<Chantier> listerTous() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        String sql = "SELECT * FROM chantier ORDER BY id_chantier DESC";
        List<Chantier> chantiers = new ArrayList<>();
        Map<Integer, Integer> avancements = new HashMap<>();
        String avancementSql = """
            SELECT phases_progression.id_chantier,
                   ROUND(AVG(phases_progression.avancement_phase)) AS avancement
            FROM (
                SELECT p.id_chantier, p.id_phase,
                       COALESCE(AVG(t.avancement), 0) AS avancement_phase
                FROM phase p
                LEFT JOIN tache t ON t.id_phase = p.id_phase
                GROUP BY p.id_chantier, p.id_phase
            ) phases_progression
            GROUP BY phases_progression.id_chantier
            """;

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) chantiers.add(mapResultSet(rs));
        }

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(avancementSql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) avancements.put(rs.getInt("id_chantier"), rs.getInt("avancement"));
        }

        for (Chantier chantier : chantiers) {
            chantier.setAvancement(avancements.getOrDefault(chantier.getIdChantier(), 0));
        }
        return chantiers;
        });
    }
    private Chantier mapResultSet(ResultSet rs) throws SQLException {
        Date sqlDateDebut = rs.getDate("date_debut");
        Date sqlDateFin = rs.getDate("date_fin_prevue");

        int chef = rs.getInt("id_chef");
        Integer idChef = rs.wasNull() ? null : chef;

        int conducteur = rs.getInt("id_conducteur");
        Integer idConducteur = rs.wasNull() ? null : conducteur;

        return new Chantier(
                rs.getInt("id_chantier"),
                rs.getString("nom"),
                rs.getString("client"),
                rs.getString("adresse"),
                rs.getBigDecimal("budget_previsionnel"),
                rs.getString("etat"),
                sqlDateDebut != null ? sqlDateDebut.toLocalDate() : null,
                sqlDateFin != null ? sqlDateFin.toLocalDate() : null,
                idChef,
                idConducteur
        );
    }
}