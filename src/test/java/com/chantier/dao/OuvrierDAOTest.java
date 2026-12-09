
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

            assertTrue(dao.ajouter(connection, ouvrier));

            Ouvrier trouve = dao.rechercherParCIN(connection, cin);
            assertNotNull(trouve);

            int id = trouve.getIdOuvrier();

            List<Ouvrier> ouvriers = dao.afficherTous(connection);
            assertTrue(ouvriers.stream()
                .anyMatch(o -> o.getIdOuvrier() == id));

            trouve.setNom("AhmedModifie");
            trouve.setSalaireJour(250.0);
            assertTrue(dao.modifier(connection, trouve));

            Ouvrier modifie = dao.rechercherParCIN(connection, cin);
            assertEquals("AhmedModifie", modifie.getNom());

            assertTrue(dao.supprimer(connection, id));

            assertNull(dao.rechercherParCIN(connection, cin));
        }
    }

    @Test
    void testerRechercheMulticritere() throws Exception {

        try (Connection connection = getConnection()) {

            List<Ouvrier> peintres = dao.rechercherAvecFiltres(
                connection, "", 4, false, 0, -1
            );

            assertTrue(peintres.stream().anyMatch(o -> o.getIdOuvrier() == 15));
            assertTrue(peintres.stream().anyMatch(o -> o.getIdOuvrier() == 16));
            assertTrue(peintres.stream().anyMatch(o -> o.getIdOuvrier() == 17));
            assertTrue(peintres.stream().anyMatch(o -> o.getIdOuvrier() == 30));
            assertFalse(peintres.stream().anyMatch(o -> o.getIdOuvrier() == 49));

            List<Ouvrier> chantier1 = dao.rechercherAvecFiltres(
                connection, "", 0, false, 1, -1
            );

            assertTrue(chantier1.stream().anyMatch(o -> o.getIdOuvrier() == 15));
            assertTrue(chantier1.stream().anyMatch(o -> o.getIdOuvrier() == 16));
            assertTrue(chantier1.stream().anyMatch(o -> o.getIdOuvrier() == 49));
            assertFalse(chantier1.stream().anyMatch(o -> o.getIdOuvrier() == 17));

            List<Ouvrier> disponibles = dao.rechercherAvecFiltres(
                connection, "", 0, true, 0, -1
            );

            assertTrue(disponibles.stream().anyMatch(o -> o.getIdOuvrier() == 17));
            assertTrue(disponibles.stream().anyMatch(o -> o.getIdOuvrier() == 30));
            assertFalse(disponibles.stream().anyMatch(o -> o.getIdOuvrier() == 15));

            List<Ouvrier> presence100 = dao.rechercherAvecFiltres(
                connection, "", 0, false, 0, 100
            );

            assertTrue(presence100.stream().anyMatch(o -> o.getIdOuvrier() == 15));
            assertTrue(presence100.stream().anyMatch(o -> o.getIdOuvrier() == 16));
            assertTrue(presence100.stream().anyMatch(o -> o.getIdOuvrier() == 30));
            assertFalse(presence100.stream().anyMatch(o -> o.getIdOuvrier() == 17));
            assertFalse(presence100.stream().anyMatch(o -> o.getIdOuvrier() == 49));

            List<Ouvrier> resultatCombine = dao.rechercherAvecFiltres(
                connection, "", 4, false, 1, 100
            );

            assertEquals(2, resultatCombine.size());
            assertTrue(resultatCombine.stream().anyMatch(o -> o.getIdOuvrier() == 15));
            assertTrue(resultatCombine.stream().anyMatch(o -> o.getIdOuvrier() == 16));
        }
    }

    @Test
    void testerStatistiquesOuvriers() throws Exception {

        try (Connection connection = getConnection()) {

            var parQualification =
                dao.statistiquesParQualification(connection);

            assertNotNull(parQualification);
            assertFalse(parQualification.isEmpty());

            assertTrue(parQualification.containsKey("Peintre"));
            assertTrue(parQualification.containsKey("Maçon"));

            int totalParQualification = parQualification.values()
                .stream()
                .mapToInt(Integer::intValue)
                .sum();

            assertTrue(totalParQualification > 0);

            var parChantier =
                dao.statistiquesParChantier(connection);

            assertNotNull(parChantier);
            assertTrue(parChantier.containsKey("Chantier 1"));
            assertEquals(3, parChantier.get("Chantier 1"));
        }
    }
}
