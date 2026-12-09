
package com.chantier.dao;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class AffectationDAOTest {

    private final AffectationDAO dao = new AffectationDAO();

    private Connection getConnection() throws Exception {
        return DriverManager.getConnection(
            "jdbc:mysql://localhost:3306/gestion_de_chantier",
            "root",
            "abdellah"
        );
    }

    @Test
    void testerAffectationEtRefusDoubleAffectation() throws Exception {

        try (Connection connection = getConnection()) {

            // Trouver un ouvrier et un chantier existants
            int idOuvrier;
            int idChantier;

            try (PreparedStatement ps = connection.prepareStatement(
                    "SELECT id_ouvrier FROM ouvrier LIMIT 1");
                 ResultSet rs = ps.executeQuery()) {

                assertTrue(rs.next(), "Aucun ouvrier disponible");
                idOuvrier = rs.getInt(1);
            }

            try (PreparedStatement ps = connection.prepareStatement(
                    "SELECT id_chantier FROM chantier LIMIT 1");
                 ResultSet rs = ps.executeQuery()) {

                assertTrue(rs.next(), "Aucun chantier disponible");
                idChantier = rs.getInt(1);
            }

            // Nettoyer une éventuelle affectation active
            try (PreparedStatement ps = connection.prepareStatement("""
                    UPDATE affectation
                    SET date_fin = CURRENT_DATE()
                    WHERE id_ouvrier = ?
                      AND date_fin IS NULL
                    """)) {
                ps.setInt(1, idOuvrier);
                ps.executeUpdate();
            }

            // Première affectation : succès
            assertTrue(
                dao.affecterOuvrier(connection, idOuvrier, idChantier)
            );

            // Deuxième affectation active : refus
            assertFalse(
                dao.affecterOuvrier(connection, idOuvrier, idChantier)
            );
        }
    }
}
