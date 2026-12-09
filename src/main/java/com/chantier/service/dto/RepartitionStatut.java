package com.chantier.service.dto;

/**
 * Répartition des tâches pour un statut donné, utilisée par le camembert
 * du tableau de bord.
 *
 * @param statut       statut canonique (« À faire », « En cours », « Terminée », « En retard »)
 * @param nombreTaches nombre de tâches dans ce statut
 * @param pourcentage  part du total, en pourcentage (0 à 100, arrondi au dixième)
 */
public record RepartitionStatut(String statut, int nombreTaches, double pourcentage) {

    public RepartitionStatut {
        if (statut == null || statut.isBlank()) {
            throw new IllegalArgumentException("Le statut ne peut pas être vide.");
        }
        if (nombreTaches < 0) {
            throw new IllegalArgumentException("Le nombre de tâches ne peut pas être négatif.");
        }
        if (pourcentage < 0 || pourcentage > 100) {
            throw new IllegalArgumentException("Le pourcentage doit être compris entre 0 et 100.");
        }
    }
}