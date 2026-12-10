package com.chantier.dao;

import com.chantier.model.Ouvrier;
import com.chantier.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class OuvrierDAO {
    /** Lister les ouvriers disponibles pour les autres modules de l'application. */
    public List<Ouvrier> afficherTous() throws SQLException {
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return afficherTous(connection);
        }
    }

    // Ajouter un ouvrier
    public boolean ajouter(Connection connection, Ouvrier ouvrier)
            throws SQLException {

        String sql = """
            INSERT INTO ouvrier
            (nom, prenom, cin, telephone, salaire_jour,
             id_qualification, actif)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, ouvrier.getNom());
            ps.setString(2, ouvrier.getPrenom());
            ps.setString(3, ouvrier.getCin());
            ps.setString(4, ouvrier.getTelephone());
            ps.setDouble(5, ouvrier.getSalaireJour());
            ps.setInt(6, ouvrier.getIdQualification());
            ps.setBoolean(7, ouvrier.isActif());

            return ps.executeUpdate() > 0;
        }
    }

    // Afficher tous les ouvriers
    public List<Ouvrier> afficherTous(Connection connection)
            throws SQLException {

        List<Ouvrier> ouvriers = new ArrayList<>();

        String sql = """
            SELECT id_ouvrier, nom, prenom, cin, telephone,
                   salaire_jour, id_qualification, actif
            FROM ouvrier
            ORDER BY id_ouvrier
            """;

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Ouvrier ouvrier = new Ouvrier(
                    rs.getInt("id_ouvrier"),
                    rs.getString("nom"),
                    rs.getString("prenom"),
                    rs.getString("cin"),
                    rs.getString("telephone"),
                    rs.getDouble("salaire_jour"),
                    rs.getInt("id_qualification"),
                    rs.getBoolean("actif")
                );

                ouvriers.add(ouvrier);
            }
        }

        return ouvriers;
    }

    // Modifier un ouvrier
    public boolean modifier(Connection connection, Ouvrier ouvrier)
            throws SQLException {

        String sql = """
            UPDATE ouvrier
            SET nom = ?, prenom = ?, cin = ?, telephone = ?,
                salaire_jour = ?, id_qualification = ?, actif = ?
            WHERE id_ouvrier = ?
            """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, ouvrier.getNom());
            ps.setString(2, ouvrier.getPrenom());
            ps.setString(3, ouvrier.getCin());
            ps.setString(4, ouvrier.getTelephone());
            ps.setDouble(5, ouvrier.getSalaireJour());
            ps.setInt(6, ouvrier.getIdQualification());
            ps.setBoolean(7, ouvrier.isActif());
            ps.setInt(8, ouvrier.getIdOuvrier());

            return ps.executeUpdate() > 0;
        }
    }

    // Supprimer un ouvrier
    public boolean supprimer(Connection connection, int idOuvrier)
            throws SQLException {

        String sql = """
            DELETE FROM ouvrier
            WHERE id_ouvrier = ?
            """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setInt(1, idOuvrier);

            return ps.executeUpdate() > 0;
        }
    }

    // Rechercher un ouvrier par CIN
    public Ouvrier rechercherParCIN(Connection connection, String cin)
            throws SQLException {

        String sql = """
            SELECT id_ouvrier, nom, prenom, cin, telephone,
                   salaire_jour, id_qualification, actif
            FROM ouvrier
            WHERE cin = ?
            """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, cin);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return new Ouvrier(
                        rs.getInt("id_ouvrier"),
                        rs.getString("nom"),
                        rs.getString("prenom"),
                        rs.getString("cin"),
                        rs.getString("telephone"),
                        rs.getDouble("salaire_jour"),
                        rs.getInt("id_qualification"),
                        rs.getBoolean("actif")
                    );
                }
            }
        }

        return null;
    }
    /** Statistiques du nombre d'ouvriers par qualification. */
    public Map<String, Integer> statistiquesParQualification(Connection connection)
            throws SQLException {
        String sql = """
            SELECT q.libelle AS qualification, COUNT(o.id_ouvrier) AS total
            FROM qualification q
            LEFT JOIN ouvrier o ON o.id_qualification = q.id_qualification
            GROUP BY q.id_qualification, q.libelle
            ORDER BY q.libelle
            """;
        Map<String, Integer> statistiques = new LinkedHashMap<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                statistiques.put(rs.getString("qualification"), rs.getInt("total"));
            }
        }
        return statistiques;
    }

    /** Statistiques du nombre d'ouvriers affectes par chantier. */
    public Map<String, Integer> statistiquesParChantier(Connection connection)
            throws SQLException {
        String sql = """
            SELECT c.nom AS chantier, COUNT(DISTINCT a.id_ouvrier) AS total
            FROM chantier c
            LEFT JOIN affectation a ON a.id_chantier = c.id_chantier
            GROUP BY c.id_chantier, c.nom
            ORDER BY c.nom
            """;
        Map<String, Integer> statistiques = new LinkedHashMap<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                statistiques.put(rs.getString("chantier"), rs.getInt("total"));
            }
        }
        return statistiques;
    }

}
