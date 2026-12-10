
package com.chantier.dao;

import com.chantier.model.Pointage;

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

    // Ajouter un pointage
    public boolean ajouter(Connection connection, Pointage p)
            throws SQLException {

        verifierPointage(connection, p);

        verifierDoublon(connection, p, 0);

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
                SELECT p.id_pointage, p.id_ouvrier, p.id_chantier,
                       p.id_user, p.date_pointage, p.statut, p.heures,
                       CONCAT(o.nom, ' ', COALESCE(o.prenom, '')) AS nom_ouvrier,
                       c.nom AS nom_chantier
                FROM pointage p
                INNER JOIN ouvrier o ON o.id_ouvrier = p.id_ouvrier
                INNER JOIN chantier c ON c.id_chantier = p.id_chantier
                ORDER BY p.date_pointage DESC, p.id_pointage DESC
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
                p.setNomOuvrier(rs.getString("nom_ouvrier"));
                p.setNomChantier(rs.getString("nom_chantier"));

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

        verifierDoublon(connection, p, p.getIdPointage());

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


    private void verifierDoublon(Connection connection, Pointage p, int idExclu)
            throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM pointage
                WHERE id_ouvrier = ? AND id_chantier = ? AND date_pointage = ?
                  AND id_pointage <> ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, p.getIdOuvrier());
            ps.setInt(2, p.getIdChantier());
            ps.setDate(3, Date.valueOf(p.getDatePointage()));
            ps.setInt(4, idExclu);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    throw new SQLException("Un pointage existe déjà pour cet ouvrier, ce chantier et cette date.");
                }
            }
        }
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
