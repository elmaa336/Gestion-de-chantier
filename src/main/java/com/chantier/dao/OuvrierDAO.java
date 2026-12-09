package com.chantier.dao;

import com.chantier.model.Ouvrier;
import com.chantier.model.Qualification;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class OuvrierDAO {
    /** Lister les ouvriers disponibles pour les autres modules de l'application. */
    public List<Ouvrier> afficherTous() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return afficherTous(connection);
            }
        });
    }

    public List<Qualification> listerQualifications() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            List<Qualification> qualifications = new ArrayList<>();
            String sql = "SELECT id_qualification, libelle FROM qualification ORDER BY libelle";
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    qualifications.add(new Qualification(
                            resultSet.getInt("id_qualification"),
                            resultSet.getString("libelle")));
                }
            }
            return qualifications;
        });
    }

    public boolean ajouter(Ouvrier ouvrier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return ajouter(connection, ouvrier);
            }
        });
    }

    public boolean modifier(Ouvrier ouvrier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return modifier(connection, ouvrier);
            }
        });
    }

    public boolean supprimer(int idOuvrier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return supprimer(connection, idOuvrier);
            }
        });
    }

    // Ajouter un ouvrier
    boolean ajouter(Connection connection, Ouvrier ouvrier)
            throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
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
        });
    }

    // Afficher tous les ouvriers
    List<Ouvrier> afficherTous(Connection connection)
            throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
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
        });
    }

    // Modifier un ouvrier
    boolean modifier(Connection connection, Ouvrier ouvrier)
            throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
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
        });
    }

    // Supprimer un ouvrier
    boolean supprimer(Connection connection, int idOuvrier)
            throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        String sql = """
            DELETE FROM ouvrier
            WHERE id_ouvrier = ?
            """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setInt(1, idOuvrier);

            return ps.executeUpdate() > 0;
        }
        });
    }

    // Rechercher un ouvrier par CIN
    Ouvrier rechercherParCIN(Connection connection, String cin)
            throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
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
        });
    }
}
