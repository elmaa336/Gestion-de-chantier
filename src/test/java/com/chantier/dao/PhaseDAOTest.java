package com.chantier.dao;

import com.chantier.model.Chantier;
import com.chantier.model.Phase;
import com.chantier.util.DatabaseException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests d'intégration du {@link PhaseDAO} contre la base locale MySQL
 * (itération 3, évolution 4). Même convention que {@link ChantierDAOTest} :
 * données de test créées puis supprimées en fin de test (nettoyage en cascade).
 */
class PhaseDAOTest {

    private final ChantierDAO chantierDAO = new ChantierDAO();
    private final PhaseDAO phaseDAO = new PhaseDAO();

    @Test
    @DisplayName("CRUD complet d'une phase : création, lecture, modification, suppression")
    void testCrudPhase() throws DatabaseException {
        // Amorcage : un chantier dédié sert de parent aux phases de test.
        Chantier chantier = new Chantier(
                "Chantier Test Phases",
                "Client Phases",
                "Agadir",
                new BigDecimal("100000.00"),
                "En cours",
                null,
                null,
                null,
                null
        );
        chantierDAO.ajouter(chantier);
        int idChantier = chantier.getIdChantier();

        try {
            // 1. Création : l'identifiant généré est renseigné sur l'objet.
            Phase phase = new Phase(
                    0, idChantier, "Gros œuvre", 1,
                    LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 1),
                    "A faire");
            phaseDAO.ajouter(phase);
            assertTrue(phase.getIdPhase() > 0, "L'identifiant généré doit être renseigné.");

            // 2. Lecture : la phase apparaît dans la liste ordonnée du chantier.
            List<Phase> phases = phaseDAO.listerParChantier(idChantier);
            assertEquals(1, phases.size());
            assertNotNull(phases.get(0));
            assertEquals("Gros œuvre", phases.get(0).getNom());
            assertEquals(1, phases.get(0).getOrdre());
            assertEquals(1, phaseDAO.compterParChantier(idChantier));

            // 3. Modification : nom et état mis à jour en base.
            phase.setNom("Gros œuvre modifié");
            phase.setEtat("En cours");
            assertTrue(phaseDAO.modifier(phase));

            Phase relue = phaseDAO.listerParChantier(idChantier).get(0);
            assertEquals("Gros œuvre modifié", relue.getNom());
            assertEquals("En cours", relue.getEtat());

            // 4. Comptage des tâches : aucune tant que la phase est vide.
            assertEquals(0, phaseDAO.compterTaches(phase.getIdPhase()));

            // 5. Suppression : la phase disparaît du chantier.
            assertTrue(phaseDAO.supprimer(phase.getIdPhase()));
            assertEquals(0, phaseDAO.compterParChantier(idChantier));
            assertTrue(phaseDAO.listerParChantier(idChantier).isEmpty());
        } finally {
            // Nettoyage : la suppression du chantier propage la cascade aux phases.
            chantierDAO.supprimer(idChantier);
        }
    }

    @Test
    @DisplayName("Les phases sont retournées ordonnées par rang puis identifiant")
    void testOrdreDesPhases() throws DatabaseException {
        Chantier chantier = new Chantier(
                "Chantier Test Ordre Phases", "Client Ordre", "Marrakech",
                BigDecimal.ZERO, "En cours", null, null, null, null);
        chantierDAO.ajouter(chantier);
        int idChantier = chantier.getIdChantier();

        try {
            // Insertion dans le désordre des rangs pour vérifier le tri SQL.
            phaseDAO.ajouter(new Phase(0, idChantier, "Finitions", 3, null, null, "A faire"));
            phaseDAO.ajouter(new Phase(0, idChantier, "Gros œuvre", 1, null, null, "A faire"));
            phaseDAO.ajouter(new Phase(0, idChantier, "Charpente", 2, null, null, "A faire"));

            List<Phase> phases = phaseDAO.listerParChantier(idChantier);
            assertEquals(3, phases.size());
            assertEquals("Gros œuvre", phases.get(0).getNom());
            assertEquals("Charpente", phases.get(1).getNom());
            assertEquals("Finitions", phases.get(2).getNom());
        } finally {
            chantierDAO.supprimer(idChantier);
        }
    }
}