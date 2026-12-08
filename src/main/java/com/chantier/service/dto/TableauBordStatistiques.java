package com.chantier.service.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Instantané immuable des statistiques du tableau de bord, produit par
 * {@link com.chantier.service.StatistiquesService}.
 *
 * @param avancementsParChantier avancement à deux niveaux par chantier actif (BarChart)
 * @param repartitionParStatut   répartition des tâches par statut (PieChart)
 * @param horodatage             date et heure du chargement, pour traçabilité
 */
public record TableauBordStatistiques(
        List<AvancementParChantier> avancementsParChantier,
        List<RepartitionStatut> repartitionParStatut,
        LocalDateTime horodatage) {

    public TableauBordStatistiques {
        // Copies défensives : l'instantané ne doit pas être modifiable après création.
        avancementsParChantier = List.copyOf(avancementsParChantier);
        repartitionParStatut = List.copyOf(repartitionParStatut);
    }
}