package com.chantier.dao;

import com.chantier.model.Chantier;
import com.chantier.model.Phase;
import com.chantier.model.Tache;
import com.chantier.model.TacheHistorique;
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
 * Tests d'intégration du {@link TacheDAO} contre la base locale MySQL
 * (itération 3, évolution 4). Même convention que {@link ChantierDAOTest} :
 * données de test créées puis supprimées en fin de test (nettoyage en cascade).
 */
class TacheDAOTest {

    private final ChantierDAO chantierDAO = new ChantierDAO();
    private final PhaseDAO phaseDAO = new PhaseDAO();
    private final TacheDAO tacheDAO = new TacheDAO();
    private final TacheHistoriqueDAO historiqueDAO = new TacheHistoriqueDAO();

    @Test
    @DisplayName("CRUD complet d'une tâche : création, lecture, modification, suppression")
    void testCrudTache() throws DatabaseException {
        // Amorcage : un chantier dédié sert de parent à la phase de test.
        Chantier chantier = new Chantier(
                "Chantier Test Tâches",
                "Client Tâches",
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
            Phase phase = new Phase(0, idChantier, "Gros œuvre", 1, null, null, "A faire");
            phaseDAO.ajouter(phase);
            int idPhase = phase.getIdPhase();

            // 1. Création : l'identifiant généré est renseigné sur l'objet.
            Tache tache = new Tache(
                    0, idPhase, null, "Coulage de la dalle",
                    LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 20), null,
                    0, "A faire", null);
            tacheDAO.ajouter(tache);
            assertTrue(tache.getIdTache() > 0, "L'identifiant généré doit être renseigné.");

            // 2. Lecture : la tâche apparaît dans la liste ordonnée de la phase.
            List<Tache> taches = tacheDAO.listerParPhase(idPhase);
            assertEquals(1, taches.size());
            assertNotNull(taches.get(0));
            assertEquals("Coulage de la dalle", taches.get(0).getTitre());
            assertEquals(LocalDate.of(2026, 1, 20), taches.get(0).getDateFinPrevue());
            assertEquals(1, tacheDAO.compterParChantier(idChantier));

            // 3. Modification : titre, avancement et état mis à jour en base.
            tache.setTitre("Coulage de la dalle modifié");
            tache.setAvancement(40);
            tache.setStatut("En cours");
            assertTrue(tacheDAO.modifier(tache));

            Tache relue = tacheDAO.listerParPhase(idPhase).get(0);
            assertEquals("Coulage de la dalle modifié", relue.getTitre());
            assertEquals(40, relue.getAvancement());
            assertEquals("En cours", relue.getStatut());

            // 4. Suppression : la tâche disparaît de la phase.
            assertTrue(tacheDAO.supprimer(tache.getIdTache()));
            assertEquals(0, tacheDAO.compterParChantier(idChantier));
            assertTrue(tacheDAO.listerParPhase(idPhase).isEmpty());
        } finally {
            // Nettoyage : la suppression du chantier propage la cascade
            // aux phases puis aux tâches.
            chantierDAO.supprimer(idChantier);
        }
    }

    @Test
    @DisplayName("Les tâches sont triées par échéance, puis par phase dans listerParChantier")
    void testOrdreDesTaches() throws DatabaseException {
        Chantier chantier = new Chantier(
                "Chantier Test Ordre Tâches", "Client Ordre", "Marrakech",
                BigDecimal.ZERO, "En cours", null, null, null, null);
        chantierDAO.ajouter(chantier);
        int idChantier = chantier.getIdChantier();

        try {
            Phase grosOeuvre = new Phase(0, idChantier, "Gros œuvre", 1, null, null, "A faire");
            phaseDAO.ajouter(grosOeuvre);
            Phase finitions = new Phase(0, idChantier, "Finitions", 2, null, null, "A faire");
            phaseDAO.ajouter(finitions);

            // Insertion dans le désordre des échéances pour vérifier le tri SQL.
            tacheDAO.ajouter(new Tache(0, grosOeuvre.getIdPhase(), null, "Coulage tardif",
                    null, LocalDate.of(2026, 3, 10), null, 0, "A faire", null));
            tacheDAO.ajouter(new Tache(0, grosOeuvre.getIdPhase(), null, "Coulage précoce",
                    null, LocalDate.of(2026, 1, 10), null, 0, "A faire", null));
            tacheDAO.ajouter(new Tache(0, finitions.getIdPhase(), null, "Peinture",
                    null, LocalDate.of(2026, 2, 10), null, 0, "A faire", null));

            List<Tache> tachesDuGrosOeuvre = tacheDAO.listerParPhase(grosOeuvre.getIdPhase());
            assertEquals(2, tachesDuGrosOeuvre.size());
            assertEquals("Coulage précoce", tachesDuGrosOeuvre.get(0).getTitre());
            assertEquals("Coulage tardif", tachesDuGrosOeuvre.get(1).getTitre());

            // listerParChantier : une seule jointure, tri par phase puis par échéance.
            List<Tache> tachesDuChantier = tacheDAO.listerParChantier(idChantier);
            assertEquals(3, tachesDuChantier.size());
            assertEquals("Coulage précoce", tachesDuChantier.get(0).getTitre());
            assertEquals("Coulage tardif", tachesDuChantier.get(1).getTitre());
            assertEquals("Peinture", tachesDuChantier.get(2).getTitre());
            assertEquals(3, tacheDAO.compterParChantier(idChantier));
        } finally {
            chantierDAO.supprimer(idChantier);
        }
    }

    @Test
    @DisplayName("La mise à jour de l'avancement journalise l'historique de la tâche")
    void testHistoriqueAvancement() throws DatabaseException {
        // Amorcage : chantier et phase dédiés à l'historique de test.
        Chantier chantier = new Chantier(
                "Chantier Test Historique", "Client Historique", "Rabat",
                BigDecimal.ZERO, "En cours", null, null, null, null);
        chantierDAO.ajouter(chantier);
        int idChantier = chantier.getIdChantier();

        try {
            Phase phase = new Phase(0, idChantier, "Second œuvre", 1, null, null, "A faire");
            phaseDAO.ajouter(phase);

            Tache tache = new Tache(0, phase.getIdPhase(), null, "Pose des menuiseries",
                    null, null, null, 0, "A faire", null);
            tacheDAO.ajouter(tache);

            // 1. Premier changement d'avancement : une entrée d'historique est écrite.
            tache.setAvancement(50);
            tache.setStatut("En cours");
            assertTrue(tacheDAO.modifierAvancement(tache, null, "Démarrage des menuiseries."));

            List<TacheHistorique> historique = historiqueDAO.listerParTache(tache.getIdTache());
            assertEquals(1, historique.size());
            assertEquals(tache.getIdTache(), historique.get(0).getIdTache());
            assertEquals(0, historique.get(0).getAvancementAvant());
            assertEquals(50, historique.get(0).getAvancementApres());
            assertEquals("Démarrage des menuiseries.", historique.get(0).getCommentaire());

            // 2. Avancement inchangé : aucune nouvelle entrée d'historique.
            assertTrue(tacheDAO.modifierAvancement(tache, null, null));
            assertEquals(1, historiqueDAO.listerParTache(tache.getIdTache()).size());
        } finally {
            // Nettoyage : la cascade supprime les tâches puis leurs historiques.
            chantierDAO.supprimer(idChantier);
        }
    }
}