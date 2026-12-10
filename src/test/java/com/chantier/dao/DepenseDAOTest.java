
package com.chantier.dao;

import com.chantier.model.Depense;
import com.chantier.util.DatabaseConnection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DepenseDAOTest {

    private Connection connection;
    private DepenseDAO depenseDAO;

    @BeforeEach
    void setUp() throws SQLException {
        connection = DatabaseConnection
                .getInstance()
                .openNewConnection();

        depenseDAO = new DepenseDAO(connection);
    }

    @AfterEach
    void tearDown() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }

    private int getFirstId(String table, String column)
            throws SQLException {

        String sql = "SELECT " + column + " FROM " + table
                + " ORDER BY " + column + " LIMIT 1";

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt(1);
            }
        }

        throw new IllegalStateException(
                "Aucune donnée trouvée dans la table " + table
        );
    }

    @Test
    void testCycleCompletCRUD() throws SQLException {

        int idChantier = getFirstId("chantier", "id_chantier");
        int idCategorie = getFirstId(
                "categorie_depense", "id_categorie"
        );
        int idUser = getFirstId("utilisateur", "id_user");

        String libelle = "TEST_DEPENSE_" + UUID.randomUUID();
        String nouvelleReference = "FACTURE_TEST_001";

        Depense depense = new Depense(
                idChantier,
                idCategorie,
                null,
                idUser,
                libelle,
                new BigDecimal("125.50"),
                LocalDate.now(),
                "FACTURE_INITIAL"
        );

        int idDepense = -1;

        try {
            // 1. Ajouter
            assertTrue(
                    depenseDAO.ajouter(depense, idUser),
                    "L'ajout de la dépense doit réussir"
            );

            // 2. Vérifier l'affichage
            List<Depense> depenses =
                    depenseDAO.afficherParChantier(idChantier);

            Depense resultat = depenses.stream()
                    .filter(d -> libelle.equals(d.getLibelle()))
                    .findFirst()
                    .orElse(null);

            assertNotNull(
                    resultat,
                    "La dépense ajoutée doit être retrouvée"
            );

            idDepense = resultat.getIdDepense();

            assertEquals(
                    new BigDecimal("125.50"),
                    resultat.getMontant()
            );

            // 3. Modifier
            resultat.setLibelle(libelle + "_MODIFIE");
            resultat.setMontant(new BigDecimal("250.75"));
            resultat.setRefFacture(nouvelleReference);

            assertTrue(
                    depenseDAO.modifier(resultat),
                    "La modification doit réussir"
            );

            // 4. Vérifier la modification
            List<Depense> apresModification =
                   depenseDAO.afficherToutes();

           final int idRecherche = idDepense;

            Depense modifiee = apresModification.stream()
        .filter(d -> d.getIdDepense() == idRecherche)
        .findFirst()
        .orElse(null);

            assertNotNull(modifiee);
            assertEquals(
                    libelle + "_MODIFIE",
                    modifiee.getLibelle()
            );
            assertEquals(
                    new BigDecimal("250.75"),
                    modifiee.getMontant()
            );
            assertEquals(
                    nouvelleReference,
                    modifiee.getRefFacture()
            );

        } finally {
            // 5. Nettoyage : supprimer uniquement la dépense de test
            if (idDepense != -1) {
                assertTrue(
                        depenseDAO.supprimer(idDepense),
                        "La suppression de la dépense de test doit réussir"
                );
            }
        }
    }
}
