package com.chantier.service;

import com.chantier.dao.DashboardDAO;
import com.chantier.dao.OuvrierDAO;
import com.chantier.dao.PointageDAO;
import com.chantier.model.Phase;
import com.chantier.service.dto.AvancementParChantier;
import com.chantier.service.dto.RepartitionStatut;
import com.chantier.service.dto.TableauBordStatistiques;
import com.chantier.util.DatabaseException;
import javafx.concurrent.Task;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Service de statistiques du tableau de bord (itération 3).
 *
 * Responsabilités :
 * <ul>
 *   <li>orchestrer le chargement des statistiques via une {@link Task} JavaFX
 *       asynchrone, afin que l'accès MySQL ne bloque jamais le thread d'application ;</li>
 *   <li>exposer le calcul d'avancement à deux niveaux en méthode pure testable ;</li>
 *   <li>normaliser les statuts et calculer les pourcentages du camembert.</li>
 * </ul>
 */
public final class StatistiquesService {

    /** Statuts canoniques affichés par le camembert, dans l'ordre d'affichage. */
    public static final List<String> STATUTS_CANONIQUES =
            List.of("À faire", "En cours", "Terminée", "En retard");

    private final DashboardDAO dashboardDAO = new DashboardDAO();
    private final OuvrierDAO ouvrierDAO = new OuvrierDAO();
    private final PointageDAO pointageDAO = new PointageDAO();

    public Map<String, Integer> statistiquesParQualification() throws DatabaseException {
        return ouvrierDAO.statistiquesParQualification();
    }

    public Map<String, Integer> statistiquesParChantier() throws DatabaseException {
        return ouvrierDAO.statistiquesParChantier();
    }

    public Map<String, Integer> statistiquesPointagesParStatut() throws DatabaseException {
        return pointageDAO.statistiquesParStatut();
    }

    /**
     * Construit la tâche asynchrone de chargement des statistiques du tableau de bord.
     * La tâche retournée doit être exécutée hors du thread d'application JavaFX
     * (par exemple dans un thread dédié) ; ses callbacks s'exécutent sur le thread FX.
     *
     * @return une {@link Task} produisant l'instantané des statistiques
     */
    public Task<TableauBordStatistiques> chargerStatistiques() {
        return new Task<>() {
            @Override
            protected TableauBordStatistiques call() throws DatabaseException {
                List<AvancementParChantier> avancements =
                        dashboardDAO.listerAvancementParChantierActif();
                Map<String, Long> comptesBruts = dashboardDAO.compterTachesParStatut();
                return new TableauBordStatistiques(
                        avancements,
                        calculerRepartition(comptesBruts),
                        LocalDateTime.now());
            }
        };
    }

    /**
     * Calcule le taux d'avancement à deux niveaux d'un chantier en mémoire :
     * <ol>
     *   <li>le taux de chaque phase est la moyenne de l'avancement de ses tâches
     *       (délégué à {@link Phase#calculerAvancement()}) ;</li>
     *   <li>le taux du chantier est la moyenne équitable des taux de ses phases.</li>
     * </ol>
     *
     * Méthode pure (sans SQL ni JavaFX), directement testable avec JUnit 5.
     *
     * @param phases les phases du chantier, possiblement vide ou nulle
     * @return le taux arrondi, entre 0 et 100
     */
    public static int calculerTauxChantier(List<Phase> phases) {
        if (phases == null || phases.isEmpty()) {
            return 0;
        }
        return (int) Math.round(phases.stream()
                .mapToInt(Phase::calculerAvancement)
                .average()
                .orElse(0));
    }

    /**
     * Normalise les comptes bruts issus de SQL puis calcule la part de chaque
     * statut canonique sur le total des tâches. Les statuts inconnus sont
     * fusionnés sous leur forme normalisée puis simplement exclus de l'affichage.
     */
    private List<RepartitionStatut> calculerRepartition(Map<String, Long> comptesBruts) {
        Map<String, Long> comptesNormalises = new HashMap<>();
        for (Map.Entry<String, Long> entree : comptesBruts.entrySet()) {
            comptesNormalises.merge(
                    normaliserStatut(entree.getKey()), entree.getValue(), Long::sum);
        }

        long total = STATUTS_CANONIQUES.stream()
                .mapToLong(compte -> comptesNormalises.getOrDefault(compte, 0L))
                .sum();

        List<RepartitionStatut> repartition = new ArrayList<>();
        for (String statut : STATUTS_CANONIQUES) {
            long nombre = comptesNormalises.getOrDefault(statut, 0L);
            double pourcentage = total == 0
                    ? 0
                    : Math.round(nombre * 1000.0 / total) / 10.0;
            repartition.add(new RepartitionStatut(statut, (int) nombre, pourcentage));
        }
        return repartition;
    }

    /**
     * Ramène tout statut stocké en base à sa forme canonique, en tolérant
     * les variantes de casse et d'accentuation (« A faire », « à faire », etc.).
     */
    private String normaliserStatut(String statutBrut) {
        if (statutBrut == null) {
            return "À faire";
        }
        String normalise = statutBrut.trim();
        return switch (normalise.toLowerCase(Locale.ROOT)) {
            case "a faire", "à faire" -> "À faire";
            case "en cours" -> "En cours";
            case "terminé", "terminée", "termine", "terminee" -> "Terminée";
            case "en retard" -> "En retard";
            default -> normalise;
        };
    }
}