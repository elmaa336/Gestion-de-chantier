
package com.chantier.dao;

import com.chantier.model.Pointage;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PointageDAO {

    public boolean ajouter(Pointage pointage) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return ajouter(connection, pointage);
            }
        });
    }

    public List<Pointage> afficherTous() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return afficherTous(connection);
            }
        });
    }

    public boolean modifier(Pointage pointage) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return modifier(connection, pointage);
            }
        });
    }

    public boolean supprimer(int idPointage) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return supprimer(connection, idPointage);
            }
        });
    }

    public Map<String, Integer> statistiquesParStatut() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return statistiquesParStatut(connection);
            }
        });
    }

    public List<Integer> afficherIdsChantiers() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return afficherIdsChantiers(connection);
            }
        });
    }

    // Ajouter un pointage
    public boolean ajouter(Connection connection, Pointage p)
            throws SQLException {

        verifierPointage(connection, p);

        String sql = """
                INSERT INTO pointage
                (id_ouvrier, id_chantier, id_user,
                 date_pointage, statut, heures)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement ps =
                     connection.prepareStatement(sql)) {

            ps.setInt(1, p.getIdOuvrier());
            ps.setInt(2, p.getIdChantier());
            ps.setInt(3, p.getIdUser());
            ps.setDate(4, Date.valueOf(p.getDatePointage()));
            ps.setString(5, p.getStatut());
            ps.setBigDecimal(6, p.getHeures());

            return ps.executeUpdate() > 0;
        }
    }

    // Afficher tous les pointages
    public List<Pointage> afficherTous(Connection connection)
            throws SQLException {

        List<Pointage> liste = new ArrayList<>();

        String sql = """
                SELECT id_pointage, id_ouvrier, id_chantier,
                       id_user, date_pointage, statut, heures
                FROM pointage
                ORDER BY date_pointage DESC, id_pointage DESC
                """;

        try (PreparedStatement ps =
                     connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Pointage p = new Pointage();

                p.setIdPointage(rs.getInt("id_pointage"));
                p.setIdOuvrier(rs.getInt("id_ouvrier"));
                p.setIdChantier(rs.getInt("id_chantier"));
                p.setIdUser(rs.getInt("id_user"));

                Date date = rs.getDate("date_pointage");

                p.setDatePointage(
                        date != null ? date.toLocalDate() : null
                );

                p.setStatut(rs.getString("statut"));
                p.setHeures(rs.getBigDecimal("heures"));

                liste.add(p);
            }
        }

        return liste;
    }

    // Modifier un pointage
    public boolean modifier(Connection connection, Pointage p)
            throws SQLException {

        verifierPointage(connection, p);

        if (p.getIdPointage() <= 0) {
            throw new SQLException("Identifiant du pointage invalide.");
        }

        String sql = """
                UPDATE pointage
                SET id_ouvrier = ?,
                    id_chantier = ?,
                    id_user = ?,
                    date_pointage = ?,
                    statut = ?,
                    heures = ?
                WHERE id_pointage = ?
                """;

        try (PreparedStatement ps =
                     connection.prepareStatement(sql)) {

            ps.setInt(1, p.getIdOuvrier());
            ps.setInt(2, p.getIdChantier());
            ps.setInt(3, p.getIdUser());
            ps.setDate(4, Date.valueOf(p.getDatePointage()));
            ps.setString(5, p.getStatut());
            ps.setBigDecimal(6, p.getHeures());
            ps.setInt(7, p.getIdPointage());

            return ps.executeUpdate() > 0;
        }
    }

    // Supprimer un pointage
    public boolean supprimer(Connection connection, int id)
            throws SQLException {

        if (id <= 0) {
            throw new SQLException("Identifiant invalide.");
        }

        String sql =
                "DELETE FROM pointage WHERE id_pointage = ?";

        try (PreparedStatement ps =
                     connection.prepareStatement(sql)) {

            ps.setInt(1, id);

            return ps.executeUpdate() > 0;
        }
    }

    // Statistiques par statut
    public Map<String, Integer> statistiquesParStatut(
            Connection connection) throws SQLException {

        Map<String, Integer> statistiques =
                new LinkedHashMap<>();

        String sql = """
                SELECT statut, COUNT(*) AS total
                FROM pointage
                GROUP BY statut
                ORDER BY statut
                """;

        try (PreparedStatement ps =
                     connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                statistiques.put(
                        rs.getString("statut"),
                        rs.getInt("total")
                );
            }
        }

        return statistiques;
    }

    // Charger les identifiants des chantiers
    public List<Integer> afficherIdsChantiers(
            Connection connection) throws SQLException {

        List<Integer> ids = new ArrayList<>();

        String sql = """
                SELECT id_chantier
                FROM chantier
                ORDER BY id_chantier
                """;

        try (PreparedStatement ps =
                     connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                ids.add(rs.getInt("id_chantier"));
            }
        }

        return ids;
    }

    // Vérification des données
    private void verifierPointage(Connection connection, Pointage p)
            throws SQLException {

        if (connection == null || connection.isClosed()) {
            throw new SQLException("Connexion à la base de données invalide.");
        }

        if (p == null) {
            throw new SQLException("Pointage invalide.");
        }

        if (p.getIdOuvrier() <= 0
                || p.getIdChantier() <= 0
                || p.getIdUser() <= 0
                || p.getDatePointage() == null
                || p.getStatut() == null
                || p.getHeures() == null) {

            throw new SQLException("Données du pointage incomplètes.");
        }

        if (!p.getStatut().equals("Present")
                && !p.getStatut().equals("Absent")) {

            throw new SQLException("Statut du pointage invalide.");
        }

        if (p.getHeures().compareTo(java.math.BigDecimal.ZERO) < 0
                || p.getHeures().compareTo(
                        new java.math.BigDecimal("24")) > 0) {

            throw new SQLException("Nombre d'heures invalide.");
        }
    }
}
