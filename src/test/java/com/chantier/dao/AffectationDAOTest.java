
package com.chantier.dao;

import com.chantier.model.Ouvrier;
import com.chantier.util.DatabaseConnection;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class AffectationDAOTest {

    private final AffectationDAO dao = new AffectationDAO();

    private Connection getConnection() throws Exception {
        return DatabaseConnection.getInstance().getConnection();
    }

    @Test
    void testerAffectationEtRefusDoubleAffectation() throws Exception {

        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);
            try {
                int idQualification;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id_qualification FROM qualification ORDER BY id_qualification LIMIT 1");
                     ResultSet resultSet = statement.executeQuery()) {
                    assertTrue(resultSet.next(), "Aucune qualification disponible");
                    idQualification = resultSet.getInt(1);
                }

                String cin = "TEST" + UUID.randomUUID().toString().substring(0, 8);
                Ouvrier ouvrier = new Ouvrier(
                        0, "Test", "Affectation", cin, "0600000000",
                        200.0, idQualification, true);
                OuvrierDAO ouvrierDAO = new OuvrierDAO();
                assertTrue(ouvrierDAO.ajouter(connection, ouvrier));
                int idOuvrier = ouvrierDAO.rechercherParCIN(connection, cin).getIdOuvrier();

                int idChantier;
                String sql = """
                        INSERT INTO chantier (nom, client, adresse, budget_previsionnel, etat)
                        VALUES (?, ?, ?, 0, 'En cours')
                        """;
                try (PreparedStatement statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {
                    String unique = UUID.randomUUID().toString();
                    statement.setString(1, "Test Affectation " + unique);
                    statement.setString(2, "Client test");
                    statement.setString(3, "Adresse test");
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        assertTrue(keys.next(), "Aucun identifiant de chantier généré");
                        idChantier = keys.getInt(1);
                    }
                }

                assertTrue(dao.affecterOuvrier(connection, idOuvrier, idChantier));
                assertFalse(dao.affecterOuvrier(connection, idOuvrier, idChantier));
            } finally {
                connection.rollback();
            }
        }
    }
}
