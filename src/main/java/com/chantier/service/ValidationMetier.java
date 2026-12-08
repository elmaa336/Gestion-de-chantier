package com.chantier.service;

import com.chantier.model.Chantier;
import com.chantier.model.Phase;
import com.chantier.model.Tache;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Validations métier centralisées et pures (itération 3, évolution 4).
 *
 * <p>Classe sans dépendance (ni JavaFX, ni JDBC) : chaque méthode lève une
 * {@link IllegalArgumentException} avec un message français explicite en cas
 * de donnée invalide, et ne retourne rien si la donnée est correcte.
 * Les contrôleurs déléguent ici leurs vérifications de formulaire.</p>
 */
public final class ValidationMetier {

    private ValidationMetier() {
        // Classe utilitaire : non instanciable.
    }

    /**
     * Valide les données d'un chantier avant persistance.
     *
     * @param nom      nom du chantier (obligatoire)
     * @param budget   budget prévisionnel (négatif interdit, null accepté)
     * @param debut    date de début (nullable)
     * @param fin      date de fin prévue (nullable, doit suivre le début)
     * @throws IllegalArgumentException si une règle est violée
     */
    public static void validerChantier(String nom, BigDecimal budget,
                                       LocalDate debut, LocalDate fin) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du chantier est obligatoire.");
        }
        if (budget != null && budget.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le budget ne peut pas être négatif.");
        }
        if (debut != null && fin != null && fin.isBefore(debut)) {
            throw new IllegalArgumentException(
                    "La date de fin prévue doit être après la date de début.");
        }
    }

    /**
     * Valide les données d'une phase avant persistance.
     *
     * @param nom   nom de la phase (obligatoire)
     * @param ordre rang dans le planning (strictement positif)
     * @param debut date de début (nullable)
     * @param fin   date de fin prévue (nullable, doit suivre le début)
     * @throws IllegalArgumentException si une règle est violée
     */
    public static void validerPhase(String nom, int ordre, LocalDate debut, LocalDate fin) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de la phase est obligatoire.");
        }
        if (ordre < 1) {
            throw new IllegalArgumentException("L'ordre de la phase doit être positif (à partir de 1).");
        }
        if (debut != null && fin != null && fin.isBefore(debut)) {
            throw new IllegalArgumentException(
                    "La date de fin prévue de la phase doit être après sa date de début.");
        }
    }

    /**
     * Valide les données d'une tâche avant persistance.
     *
     * @param titre      intitulé de la tâche (obligatoire)
     * @param avancement pourcentage d'avancement, bornes 0 à 100 incluses
     * @param debut      date de début (nullable)
     * @param fin        date de fin prévue (nullable, doit suivre le début)
     * @throws IllegalArgumentException si une règle est violée
     */
    public static void validerTache(String titre, int avancement,
                                    LocalDate debut, LocalDate fin) {
        if (titre == null || titre.isBlank()) {
            throw new IllegalArgumentException("Le titre de la tâche est obligatoire.");
        }
        if (avancement < 0 || avancement > 100) {
            throw new IllegalArgumentException(
                    "L'avancement doit être compris entre 0 et 100 %.");
        }
        if (debut != null && fin != null && fin.isBefore(debut)) {
            throw new IllegalArgumentException(
                    "La date de fin prévue de la tâche doit être après sa date de début.");
        }
    }

    /**
     * Valide la cohérence d'un chantier complet (avant DAO).
     *
     * @param chantier le chantier à contrôler (non nul)
     * @throws IllegalArgumentException si une règle est violée
     */
    public static void validerChantier(Chantier chantier) {
        if (chantier == null) {
            throw new IllegalArgumentException("Le chantier à valider ne peut pas être nul.");
        }
        validerChantier(chantier.getNom(), chantier.getBudgetPrevisionnel(),
                chantier.getDateDebut(), chantier.getDateFinPrevue());
    }

    /**
     * Valide la cohérence d'une phase complète (avant DAO).
     *
     * @param phase la phase à contrôler (non nulle)
     * @throws IllegalArgumentException si une règle est violée
     */
    public static void validerPhase(Phase phase) {
        if (phase == null) {
            throw new IllegalArgumentException("La phase à valider ne peut pas être nulle.");
        }
        validerPhase(phase.getNom(), phase.getOrdre(),
                phase.getDateDebut(), phase.getDateFinPrevue());
    }

    /**
     * Valide la cohérence d'une tâche complète (avant DAO).
     *
     * @param tache la tâche à contrôler (non nulle)
     * @throws IllegalArgumentException si une règle est violée
     */
    public static void validerTache(Tache tache) {
        if (tache == null) {
            throw new IllegalArgumentException("La tâche à valider ne peut pas être nulle.");
        }
        validerTache(tache.getTitre(), tache.getAvancement(),
                tache.getDateDebut(), tache.getDateFinPrevue());
    }
}