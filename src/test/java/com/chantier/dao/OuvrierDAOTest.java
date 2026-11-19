
package com.chantier.dao;

import com.chantier.model.Ouvrier;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class OuvrierDAOTest {

    private final OuvrierDAO dao = new OuvrierDAO();

    private Connection getConnection() throws Exception {
        return DriverManager.getConnection(
            "jdbc:mysql://localhost:3306/gestion_de_chantier",
            "root",
            "abdellah"
        );
    }

    @Test
    void testerCycleCRUD() throws Exception {

        String cin = "TEST" + UUID.randomUUID()
                              .toString().substring(0, 8);

        try (Connection connection = getConnection()) {

            Ouvrier ouvrier = new Ouvrier(
                0,
                "Test",
                "Ahmed",
                cin,
                "0600000000",
                200.0,
                1,
                true
            );

            // Ajouter
            assertTrue(dao.ajouter(connection, ouvrier));

            // Rechercher par CIN
            Ouvrier trouve = dao.rechercherParCIN(connection, cin);
            assertNotNull(trouve);

            int id = trouve.getIdOuvrier();

            // Afficher tous
            List<Ouvrier> ouvriers = dao.afficherTous(connection);
            assertTrue(ouvriers.stream()
                .anyMatch(o -> o.getIdOuvrier() == id));

            // Modifier
            trouve.setNom("AhmedModifie");
            trouve.setSalaireJour(250.0);
            assertTrue(dao.modifier(connection, trouve));

            // VÃ©rifier la modification
            Ouvrier modifie = dao.rechercherParCIN(connection, cin);
            assertEquals("AhmedModifie", modifie.getNom());

            // Supprimer
            assertTrue(dao.supprimer(connection, id));

            // VÃ©rifier la suppression
            assertNull(dao.rechercherParCIN(connection, cin));
        }
    }
}

