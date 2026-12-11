
package com.chantier.dao;

import com.chantier.model.Ouvrier;
import org.junit.jupiter.api.Test;
import com.chantier.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class OuvrierDAOTest {

    private final OuvrierDAO dao = new OuvrierDAO();

    private Connection getConnection() throws Exception {
        return DatabaseConnection.getInstance().getConnection();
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
            connection.setAutoCommit(false);
            try {
                int peintre = qualificationId(connection, "Peintre");
                int maçon = qualificationId(connection, "Maçon");
                int chantier = creerChantier(connection, "Recherche");
                int autreChantier = creerChantier(connection, "Autre");

                int peintre100A = creerOuvrier(connection, peintre);
                int peintre100B = creerOuvrier(connection, peintre);
                int peintre50 = creerOuvrier(connection, peintre);
                int peintreSansPresence = creerOuvrier(connection, peintre);
                int maconDisponible = creerOuvrier(connection, maçon);

                affecter(connection, peintre100A, chantier);
                affecter(connection, peintre100B, chantier);
                affecter(connection, peintreSansPresence, autreChantier);

                ajouterPointage(connection, peintre100A, chantier, "Present");
                ajouterPointage(connection, peintre100A, chantier, "Present");
                ajouterPointage(connection, peintre100B, chantier, "Present");
                ajouterPointage(connection, peintre50, chantier, "Present");
                ajouterPointage(connection, peintre50, chantier, "Absent");

                List<Ouvrier> peintres = dao.rechercherAvecFiltres(
                    connection, "", peintre, false, 0, -1
                );

                assertTrue(peintres.size() >= 4);
                assertTrue(contient(peintres, peintre100A));
                assertTrue(contient(peintres, peintre100B));
                assertTrue(contient(peintres, peintre50));
                assertTrue(contient(peintres, peintreSansPresence));
                assertFalse(contient(peintres, maconDisponible));

                List<Ouvrier> ouvriersDuChantier = dao.rechercherAvecFiltres(
                    connection, "", 0, false, chantier, -1
                );

                assertEquals(2, ouvriersDuChantier.size());
                assertTrue(contient(ouvriersDuChantier, peintre100A));
                assertTrue(contient(ouvriersDuChantier, peintre100B));
                assertFalse(contient(ouvriersDuChantier, peintre50));
                assertFalse(contient(ouvriersDuChantier, peintreSansPresence));

                List<Ouvrier> disponibles = dao.rechercherAvecFiltres(
                    connection, "", 0, true, 0, -1
                );

                assertTrue(contient(disponibles, peintre50));
                assertTrue(contient(disponibles, maconDisponible));
                assertFalse(contient(disponibles, peintre100A));
                assertFalse(contient(disponibles, peintre100B));
                assertFalse(contient(disponibles, peintreSansPresence));

                List<Ouvrier> presence100 = dao.rechercherAvecFiltres(
                    connection, "", 0, false, 0, 100
                );

                assertTrue(contient(presence100, peintre100A));
                assertTrue(contient(presence100, peintre100B));
                assertFalse(contient(presence100, peintre50));
                assertFalse(contient(presence100, peintreSansPresence));

                List<Ouvrier> resultatCombine = dao.rechercherAvecFiltres(
                    connection, "", peintre, false, chantier, 100
                );

                assertEquals(2, resultatCombine.size());
                assertTrue(contient(resultatCombine, peintre100A));
                assertTrue(contient(resultatCombine, peintre100B));
            } finally {
                connection.rollback();
            }
        }
    }

    @Test
    void testerStatistiquesOuvriers() throws Exception {

        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);
            try {
                int peintre = qualificationId(connection, "Peintre");
                int maçon = qualificationId(connection, "Maçon");
                int chantier = creerChantier(connection, "Statistiques");

                creerOuvrier(connection, peintre);
                creerOuvrier(connection, peintre);
                int ouvrierMacon = creerOuvrier(connection, maçon);
                int ouvrierPeintre = creerOuvrier(connection, peintre);

                affecter(connection, ouvrierMacon, chantier);
                affecter(connection, ouvrierPeintre, chantier);

                var parQualification =
                    dao.statistiquesParQualification(connection);

                assertNotNull(parQualification);
                assertTrue(parQualification.containsKey("Peintre"));
                assertTrue(parQualification.containsKey("Maçon"));
                assertTrue(parQualification.get("Peintre") >= 3);
                assertTrue(parQualification.get("Maçon") >= 1);

                var parChantier = dao.statistiquesParChantier(connection);

                assertNotNull(parChantier);
                assertEquals(2, parChantier.get("Chantier " + chantier));
            } finally {
                connection.rollback();
            }
        }
    }

    private int qualificationId(Connection connection, String libelle) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id_qualification FROM qualification WHERE libelle = ?")) {
            statement.setString(1, libelle);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next(), "Qualification de test absente : " + libelle);
                return resultSet.getInt(1);
            }
        }
    }

    private int creerOuvrier(Connection connection, int idQualification) throws Exception {
        String cin = "TEST" + UUID.randomUUID().toString().substring(0, 8);
        Ouvrier ouvrier = new Ouvrier(
                0, "Test", "Ouvrier", cin, "0600000000", 200.0, idQualification, true);
        assertTrue(dao.ajouter(connection, ouvrier));
        return dao.rechercherParCIN(connection, cin).getIdOuvrier();
    }

    private int creerChantier(Connection connection, String suffixe) throws Exception {
        String sql = """
                INSERT INTO chantier (nom, client, adresse, budget_previsionnel, etat)
                VALUES (?, ?, ?, 0, 'En cours')
                """;
        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            String unique = UUID.randomUUID().toString();
            statement.setString(1, "Test " + suffixe + " " + unique);
            statement.setString(2, "Client test");
            statement.setString(3, "Adresse test");
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                assertTrue(keys.next(), "Aucun identifiant de chantier généré");
                return keys.getInt(1);
            }
        }
    }

    private void affecter(Connection connection, int idOuvrier, int idChantier)
            throws Exception {
        assertTrue(new AffectationDAO().affecterOuvrier(connection, idOuvrier, idChantier));
    }

    private void ajouterPointage(
            Connection connection, int idOuvrier, int idChantier, String statut)
            throws Exception {
        String sql = """
                INSERT INTO pointage (id_ouvrier, id_chantier, id_user, date_pointage, statut)
                SELECT ?, ?, id_user, CURRENT_DATE(), ?
                FROM utilisateur
                ORDER BY id_user
                LIMIT 1
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idOuvrier);
            statement.setInt(2, idChantier);
            statement.setString(3, statut);
            assertEquals(1, statement.executeUpdate(),
                    "La base de test doit contenir au moins un utilisateur");
        }
    }

    private boolean contient(List<Ouvrier> ouvriers, int idOuvrier) {
        return ouvriers.stream().anyMatch(ouvrier -> ouvrier.getIdOuvrier() == idOuvrier);
    }
}
