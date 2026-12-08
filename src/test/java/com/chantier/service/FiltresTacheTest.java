package com.chantier.service;

import com.chantier.model.Tache;
import com.chantier.model.filtre.CriteresFiltrageTache;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests unitaires purs du filtrage multicritères des tâches
 * ({@link FiltresMetier#predicatTache}, itération 3, évolution 4).
 */
class FiltresTacheTest {

    @Test
    @DisplayName("Des critères neutres laissent passer toutes les tâches")
    void criteresNeutres() {
        Predicate<Tache> filtre = FiltresMetier.predicatTache(CriteresFiltrageTache.neutre());
        assertTrue(filtre.test(tache("Coulissage", "En cours", 40,
                LocalDate.now().plusDays(5), null)));
        assertTrue(filtre.test(tache(null, null, 0, null, null)));
    }

    @Test
    @DisplayName("La recherche porte sur le titre et le responsable")
    void rechercheTextuelle() {
        Predicate<Tache> parTitre = FiltresMetier.predicatTache(
                new CriteresFiltrageTache("coulis", null, null, null, null, null));
        assertTrue(parTitre.test(tache("Coulissage des semelles", "En cours", 10,
                null, null)));

        Predicate<Tache> parResponsable = FiltresMetier.predicatTache(
                new CriteresFiltrageTache("ahmed", null, null, null, null, null));
        assertTrue(parResponsable.test(tache("Peinture", "En cours", 0,
                null, "Ahmed Benali")));

        assertFalse(parTitre.test(tache("Plomberie", "En cours", 0, null, null)));
    }

    @Test
    @DisplayName("Le filtre de statut compare insensiblement à la casse")
    void filtreStatut() {
        Predicate<Tache> filtre = FiltresMetier.predicatTache(
                new CriteresFiltrageTache(null, "en cours", null, null, null, null));
        assertTrue(filtre.test(tache("A", "En cours", 30, null, null)));
        assertFalse(filtre.test(tache("B", "A faire", 0, null, null)));
    }

    @Test
    @DisplayName("Le statut virtuel « En retard » s'appuie sur estEnRetard()")
    void statutEnRetard() {
        Predicate<Tache> filtre = FiltresMetier.predicatTache(
                new CriteresFiltrageTache(null, "En retard", null, null, null, null));

        // Échéance passée, avancement < 100 → en retard.
        assertTrue(filtre.test(tache("A", "En cours", 40,
                LocalDate.now().minusDays(1), null)));
        // Échéance passée mais terminée → plus en retard.
        assertFalse(filtre.test(tache("B", "Terminée", 100,
                LocalDate.now().minusDays(1), null)));
        // Échéance future → pas en retard.
        assertFalse(filtre.test(tache("C", "En cours", 10,
                LocalDate.now().plusDays(10), null)));
    }

    @Test
    @DisplayName("La plage de dates utilise le recouvrement d'intervalles")
    void recouvrementDePlage() {
        Predicate<Tache> filtre = FiltresMetier.predicatTache(
                new CriteresFiltrageTache(null, null,
                        LocalDate.of(2026, 6, 15), LocalDate.of(2026, 7, 15),
                        null, null));
        assertTrue(filtre.test(tache("A", "En cours", 0,
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30), null)));
        assertFalse(filtre.test(tache("B", "En cours", 0,
                LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31), null)));
        // Tâche sans date : exclue par une plage active.
        assertFalse(filtre.test(tache("C", "En cours", 0, null, null)));
    }

    @Test
    @DisplayName("Les seuils d'avancement min et max sont inclusifs")
    void seuilsAvancement() {
        Predicate<Tache> filtre = FiltresMetier.predicatTache(
                new CriteresFiltrageTache(null, null, null, null, 25, 75));
        assertTrue(filtre.test(tache("A", "En cours", 25, null, null)));
        assertTrue(filtre.test(tache("B", "En cours", 75, null, null)));
        assertFalse(filtre.test(tache("C", "En cours", 24, null, null)));
        assertFalse(filtre.test(tache("D", "En cours", 76, null, null)));
    }

    /** Fabrique une tâche complète (échéance seule) pour les tests de filtrage. */
    private static Tache tache(String titre, String statut, int avancement,
                               LocalDate fin, String responsable) {
        return tache(titre, statut, avancement, null, fin, responsable);
    }

    /** Fabrique une tâche avec plage de dates complète (début et fin prévue). */
    private static Tache tache(String titre, String statut, int avancement,
                               LocalDate debut, LocalDate fin, String responsable) {
        Tache tache = new Tache();
        tache.setTitre(titre);
        if (statut != null) {
            tache.setStatut(statut);
        }
        tache.setAvancement(avancement);
        tache.setDateDebut(debut);
        tache.setDateFinPrevue(fin);
        tache.setNomResponsable(responsable);
        return tache;
    }
}