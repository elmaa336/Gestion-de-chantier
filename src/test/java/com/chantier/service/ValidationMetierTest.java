package com.chantier.service;

import com.chantier.model.Chantier;
import com.chantier.model.Phase;
import com.chantier.model.Tache;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests unitaires purs de {@link ValidationMetier} (itération 3, évolution 4).
 * Aucune base de données ni JavaFX requis.
 */
class ValidationMetierTest {

    @Nested
    @DisplayName("Validation d'un chantier")
    class ChantierRegles {

        @Test
        @DisplayName("Un nom vide ou nul est refusé")
        void nomObligatoire() {
            assertThrows(IllegalArgumentException.class,
                    () -> ValidationMetier.validerChantier("  ", null, null, null));
            assertThrows(IllegalArgumentException.class,
                    () -> ValidationMetier.validerChantier(null, null, null, null));
        }

        @Test
        @DisplayName("Un budget négatif est refusé")
        void budgetNegatif() {
            assertThrows(IllegalArgumentException.class,
                    () -> ValidationMetier.validerChantier(
                            "Villa", new BigDecimal("-1.00"), null, null));
        }

        @Test
        @DisplayName("Un budget nul est accepté")
        void budgetNulAccepte() {
            assertDoesNotThrow(() -> ValidationMetier.validerChantier(
                    "Villa", null, null, null));
        }

        @Test
        @DisplayName("Une date de fin antérieure au début est refusée")
        void datesInvertees() {
            assertThrows(IllegalArgumentException.class,
                    () -> ValidationMetier.validerChantier(
                            "Villa", BigDecimal.ZERO,
                            LocalDate.of(2026, 6, 1), LocalDate.of(2026, 5, 1)));
        }

        @Test
        @DisplayName("Un chantier cohérent est accepté")
        void chantierValide() {
            assertDoesNotThrow(() -> ValidationMetier.validerChantier(
                    "Villa", new BigDecimal("250000.00"),
                    LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)));
        }

        @Test
        @DisplayName("La surcharge objet rejette un chantier nul")
        void objetNul() {
            assertThrows(IllegalArgumentException.class,
                    () -> ValidationMetier.validerChantier((Chantier) null));
        }

        @Test
        @DisplayName("La surcharge objet délègue aux règles champ par champ")
        void objetInvalide() {
            Chantier chantier = new Chantier();
            chantier.setNom("");
            assertThrows(IllegalArgumentException.class,
                    () -> ValidationMetier.validerChantier(chantier));
        }
    }

    @Nested
    @DisplayName("Validation d'une phase")
    class PhaseRegles {

        @Test
        @DisplayName("Un nom vide est refusé")
        void nomObligatoire() {
            assertThrows(IllegalArgumentException.class,
                    () -> ValidationMetier.validerPhase("", 1, null, null));
        }

        @Test
        @DisplayName("Un ordre inférieur à 1 est refusé")
        void ordrePositif() {
            assertThrows(IllegalArgumentException.class,
                    () -> ValidationMetier.validerPhase("Gros œuvre", 0, null, null));
        }

        @Test
        @DisplayName("Une phase cohérente est acceptée")
        void phaseValide() {
            assertDoesNotThrow(() -> ValidationMetier.validerPhase(
                    "Gros œuvre", 1,
                    LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 1)));
        }

        @Test
        @DisplayName("La surcharge objet rejette une phase nulle")
        void objetNul() {
            assertThrows(IllegalArgumentException.class,
                    () -> ValidationMetier.validerPhase((Phase) null));
        }
    }

    @Nested
    @DisplayName("Validation d'une tâche")
    class TacheRegles {

        @Test
        @DisplayName("Un titre vide est refusé")
        void titreObligatoire() {
            assertThrows(IllegalArgumentException.class,
                    () -> ValidationMetier.validerTache("   ", 0, null, null));
        }

        @Test
        @DisplayName("Un avancement hors [0, 100] est refusé")
        void avancementBornes() {
            assertThrows(IllegalArgumentException.class,
                    () -> ValidationMetier.validerTache(" Coulissage", -1, null, null));
            assertThrows(IllegalArgumentException.class,
                    () -> ValidationMetier.validerTache(" Coulissage", 101, null, null));
        }

        @Test
        @DisplayName("Les bornes 0 et 100 sont acceptées")
        void avancementLimites() {
            assertDoesNotThrow(() -> ValidationMetier.validerTache("Peinture", 0, null, null));
            assertDoesNotThrow(() -> ValidationMetier.validerTache("Peinture", 100, null, null));
        }

        @Test
        @DisplayName("Une tâche cohérente est acceptée")
        void tacheValide() {
            assertDoesNotThrow(() -> ValidationMetier.validerTache(
                    "Coulissage", 50,
                    LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 15)));
        }

        @Test
        @DisplayName("La surcharge objet rejette une tâche nulle")
        void objetNul() {
            assertThrows(IllegalArgumentException.class,
                    () -> ValidationMetier.validerTache((Tache) null));
        }
    }
}