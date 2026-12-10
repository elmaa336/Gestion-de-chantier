
package com.chantier.dao;

import com.chantier.model.Ouvrier;
import com.chantier.model.Qualification;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OuvrierDAO {
    /** Lister les ouvriers disponibles pour les autres modules de l'application. */
    public List<Ouvrier> afficherTous() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return afficherTous(connection);
            }
        });
    }

    public Map<String, Integer> statistiquesParQualification() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return statistiquesParQualification(connection);
            }
        });
    }

    public Map<String, Integer> statistiquesParChantier() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return statistiquesParChantier(connection);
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
                ouvriers.add(mapperOuvrier(rs));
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
                    return mapperOuvrier(rs);
                }
            }
        }

        return null;
        });
    }

    // ==========================================
    // RECHERCHER PAR NOM, PRENOM OU CIN
    // ==========================================

    public List<Ouvrier> rechercherOuvriers(
            Connection connection,
            String recherche
    ) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {

        List<Ouvrier> ouvriers = new ArrayList<>();

        String sql = """
            SELECT id_ouvrier, nom, prenom, cin, telephone,
                   salaire_jour, id_qualification, actif
            FROM ouvrier
            WHERE nom LIKE ?
               OR prenom LIKE ?
               OR cin LIKE ?
            ORDER BY id_ouvrier
            """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            String texte = recherche == null ? "" : recherche.trim();
            String filtre = "%" + texte + "%";

            ps.setString(1, filtre);
            ps.setString(2, filtre);
            ps.setString(3, filtre);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    ouvriers.add(mapperOuvrier(rs));
                }
            }
        }

        return ouvriers;
        });
    }

    // ==========================================
    // RECHERCHE AVANCEE
    // QUALIFICATION + DISPONIBILITE
    // ==========================================

    public List<Ouvrier> rechercherAvance(
            Connection connection,
            int idQualification,
            boolean disponiblesSeulement
    ) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {

        List<Ouvrier> ouvriers = new ArrayList<>();

        String sql = """
            SELECT o.id_ouvrier, o.nom, o.prenom, o.cin,
                   o.telephone, o.salaire_jour,
                   o.id_qualification, o.actif
            FROM ouvrier o
            WHERE (? = 0 OR o.id_qualification = ?)
              AND o.actif = 1
              AND (
                  ? = FALSE
                  OR NOT EXISTS (
                      SELECT 1
                      FROM affectation a
                      WHERE a.id_ouvrier = o.id_ouvrier
                        AND a.date_fin IS NULL
                  )
              )
            ORDER BY o.nom, o.prenom
            """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setInt(1, idQualification);
            ps.setInt(2, idQualification);
            ps.setBoolean(3, disponiblesSeulement);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    ouvriers.add(mapperOuvrier(rs));
                }
            }
        }

        return ouvriers;
        });
    }

    // ==========================================
    // STATISTIQUES PAR QUALIFICATION
    // ==========================================

    public Map<String, Integer> statistiquesParQualification(
            Connection connection
    ) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {

        Map<String, Integer> statistiques = new HashMap<>();

        String sql = """
            SELECT q.libelle, COUNT(o.id_ouvrier) AS total
            FROM qualification q
            LEFT JOIN ouvrier o
                ON q.id_qualification = o.id_qualification
            GROUP BY q.id_qualification, q.libelle
            ORDER BY q.libelle
            """;

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                statistiques.put(
                    rs.getString("libelle"),
                    rs.getInt("total")
                );
            }
        }

        return statistiques;
        });
    }

    // ==========================================
    // STATISTIQUES PAR CHANTIER
    // ==========================================

    public Map<String, Integer> statistiquesParChantier(
            Connection connection
    ) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {

        Map<String, Integer> statistiques = new HashMap<>();

        String sql = """
            SELECT
                CONCAT('Chantier ', a.id_chantier) AS chantier,
                COUNT(DISTINCT a.id_ouvrier) AS total
            FROM affectation a
            WHERE a.date_fin IS NULL
            GROUP BY a.id_chantier
            ORDER BY a.id_chantier
            """;

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                statistiques.put(
                    rs.getString("chantier"),
                    rs.getInt("total")
                );
            }
        }

        return statistiques;
        });
    }

    // ==========================================
    // RECHERCHE MULTICRITERE EXISTANTE
    // TEXTE + QUALIFICATION + DISPONIBILITE
    // ==========================================

    public List<Ouvrier> rechercherAvecFiltres(
            String recherche,
            int idQualification,
            boolean disponiblesSeulement,
            int idChantier,
            double tauxPresenceMinimum
    ) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return rechercherAvecFiltres(
                        connection,
                        recherche,
                        idQualification,
                        disponiblesSeulement,
                        idChantier,
                        tauxPresenceMinimum);
            }
        });
    }

    public List<Ouvrier> rechercherAvecFiltres(
            Connection connection,
            String recherche,
            int idQualification,
            boolean disponiblesSeulement
    ) throws DatabaseException {

        return rechercherAvecFiltres(
            connection,
            recherche,
            idQualification,
            disponiblesSeulement,
            0,
            -1
        );
    }

    // ==========================================
    // RECHERCHE MULTICRITERE AVANCEE
    // TEXTE + QUALIFICATION + DISPONIBILITE
    // + CHANTIER + TAUX DE PRESENCE
    // ==========================================

    public List<Ouvrier> rechercherAvecFiltres(
            Connection connection,
            String recherche,
            int idQualification,
            boolean disponiblesSeulement,
            int idChantier,
            double tauxPresenceMinimum
    ) throws DatabaseException {
            return SqlExceptionHandler.call(() -> {

        List<Ouvrier> ouvriers = new ArrayList<>();

        String sql = """
            SELECT
                o.id_ouvrier,
                o.nom,
                o.prenom,
                o.cin,
                o.telephone,
                o.salaire_jour,
                o.id_qualification,
                o.actif,
                COALESCE(stats.taux_presence, 0) AS taux_presence

            FROM ouvrier o

            LEFT JOIN (
                SELECT
                    id_ouvrier,
                    ROUND(
                        100.0 * SUM(
                            CASE
                                WHEN statut = 'Present' THEN 1
                                ELSE 0
                            END
                        ) / NULLIF(COUNT(*), 0),
                        2
                    ) AS taux_presence
                FROM pointage
                GROUP BY id_ouvrier
            ) stats ON stats.id_ouvrier = o.id_ouvrier

            WHERE (
                ? = ''
                OR o.nom LIKE ?
                OR o.prenom LIKE ?
                OR o.cin LIKE ?
            )

            AND (? = 0 OR o.id_qualification = ?)

            AND (
                ? = FALSE
                OR NOT EXISTS (
                    SELECT 1
                    FROM affectation a
                    WHERE a.id_ouvrier = o.id_ouvrier
                      AND a.date_fin IS NULL
                )
            )

            AND (
                ? = 0
                OR EXISTS (
                    SELECT 1
                    FROM affectation a
                    WHERE a.id_ouvrier = o.id_ouvrier
                      AND a.id_chantier = ?
                      AND a.date_fin IS NULL
                )
            )

            AND (
                ? < 0
                OR COALESCE(stats.taux_presence, 0) >= ?
            )

            ORDER BY o.nom, o.prenom
            """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            String texte = recherche == null ? "" : recherche.trim();
            String filtre = "%" + texte + "%";

            ps.setString(1, texte);
            ps.setString(2, filtre);
            ps.setString(3, filtre);
            ps.setString(4, filtre);

            ps.setInt(5, idQualification);
            ps.setInt(6, idQualification);

            ps.setBoolean(7, disponiblesSeulement);

            ps.setInt(8, idChantier);
            ps.setInt(9, idChantier);

            ps.setDouble(10, tauxPresenceMinimum);
            ps.setDouble(11, tauxPresenceMinimum);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    ouvriers.add(mapperOuvrier(rs));
                }
            }
        }

        return ouvriers;
        });
    }

    // ==========================================
    // MAPPING RESULTSET VERS OBJET OUVRIER
    // ==========================================

    private Ouvrier mapperOuvrier(ResultSet rs) throws SQLException {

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
