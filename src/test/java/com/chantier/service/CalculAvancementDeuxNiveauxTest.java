package com.chantier.service;

import com.chantier.model.Phase;
import com.chantier.model.Tache;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests unitaires purs du calcul d'avancement à deux niveaux
 * ({@link StatistiquesService#calculerTauxChantier(List)}, itération 3,
 * évolution 4). Règle testée : moyenne des tâches par phase, puis moyenne
 * équitable des phases par chantier.
 */
class CalculAvancementDeuxNiveauxTest {

    @Test
    @DisplayName("Un chantier sans phase (liste nulle ou vide) affiche 0 %")
    void chantierSansPhase() {
        assertEquals(0, StatistiquesService.calculerTauxChantier(null));
        assertEquals(0, StatistiquesService.calculerTauxChantier(List.of()));
    }

    @Test
    @DisplayName("Une phase sans tâche compte pour 0 %")
    void phaseSansTache() {
        Phase phase = new Phase(1, 1, "Gros œuvre", 1, null, null, "A faire");
        assertEquals(0, StatistiquesService.calculerTauxChantier(List.of(phase)));
    }

    @Test
    @DisplayName("Le taux d'une phase est la moyenne de l'avancement de ses tâches")
    void moyenneDesTachesParPhase() {
        Phase phase = new Phase(1, 1, "Gros œuvre", 1, null, null, "En cours");
        phase.getTaches().add(tache(20));
        phase.getTaches().add(tache(80));
        assertEquals(50, phase.calculerAvancement());
        assertEquals(50, StatistiquesService.calculerTauxChantier(List.of(phase)));
    }

    @Test
    @DisplayName("Moyenne équitable des phases, indépendamment du nombre de tâches")
    void moyenneEquitableDesPhases() {
        // Phase 1 : 3 tâches à 100 % → 100 %.
        Phase rapide = new Phase(1, 1, "Phase rapide", 1, null, null, "En cours");
        rapide.getTaches().add(tache(100));
        rapide.getTaches().add(tache(100));
        rapide.getTaches().add(tache(100));

        // Phase 2 : 1 seule tâche à 0 % → 0 %.
        Phase lente = new Phase(2, 1, "Phase lente", 2, null, null, "En cours");
        lente.getTaches().add(tache(0));

        // Moyenne équitable : (100 + 0) / 2 = 50, et NON (300 + 0) / 4 = 75.
        assertEquals(50, StatistiquesService.calculerTauxChantier(List.of(rapide, lente)));
    }

    @Test
    @DisplayName("Le résultat est arrondi à l'entier le plus proche")
    void arrondi() {
        // Phases à 33 % et 34 % → moyenne 33,5 → arrondie à 34 (Math.round).
        Phase a = new Phase(1, 1, "A", 1, null, null, "En cours");
        a.getTaches().add(tache(33));
        Phase b = new Phase(2, 1, "B", 2, null, null, "En cours");
        b.getTaches().add(tache(34));
        assertEquals(34, StatistiquesService.calculerTauxChantier(List.of(a, b)));
    }

    @Test
    @DisplayName("Un chantier entièrement terminé atteint 100 %")
    void chantierTermine() {
        Phase phase = new Phase(1, 1, "Finitions", 1, null, null, "En cours");
        phase.getTaches().add(tache(100));
        phase.getTaches().add(tache(100));
        assertEquals(100, StatistiquesService.calculerTauxChantier(List.of(phase)));
    }

    /** Fabrique une tâche à l'avancement donné, échéance future (non en retard). */
    private static Tache tache(int avancement) {
        Tache tache = new Tache();
        tache.setAvancement(avancement);
        tache.setDateFinPrevue(LocalDate.now().plusDays(30));
        return tache;
    }
}