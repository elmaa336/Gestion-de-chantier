package com.chantier.service.dto;

/**
 * Taux d'avancement à deux niveaux d'un chantier actif.
 * Le taux est la moyenne équitable des taux de chaque phase,
 * chaque phase étant elle-même la moyenne de l'avancement de ses tâches.
 *
 * @param idChantier    identifiant technique du chantier
 * @param nomChantier   nom affiché du chantier
 * @param tauxAvancement avancement global, en pourcentage (0 à 100)
 */
public record AvancementParChantier(int idChantier, String nomChantier, int tauxAvancement) {

    public AvancementParChantier {
        if (tauxAvancement < 0 || tauxAvancement > 100) {
            throw new IllegalArgumentException(
                    "Le taux d'avancement doit être compris entre 0 et 100.");
        }
    }
}