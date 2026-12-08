package com.chantier.view.chart;

import com.chantier.service.dto.RepartitionStatut;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Tooltip;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Fabrique du PieChart du tableau de bord (itération 3).
 * Illustre la répartition des tâches par statut (À faire, En cours, Terminée,
 * En retard) avec pourcentages dynamiques dans les libellés et infobulles au survol.
 */
public final class PieChartStatutsTaches {

    /** Couleurs fixes par statut, cohérentes d'un rafraîchissement à l'autre. */
    private static final Map<String, String> COULEURS_PAR_STATUT = Map.of(
            "À faire", "#94A3B8",
            "En cours", "#3B82F6",
            "Terminée", "#10B981",
            "En retard", "#EF4444");

    private PieChartStatutsTaches() {
        // Classe utilitaire : non instanciable.
    }

    /**
     * Construit un PieChart interactif à partir de la répartition fournie.
     * Les parts à zéro sont omises pour garder le graphique lisible.
     *
     * @param donnees répartition des tâches par statut, dans l'ordre canonique
     * @return un graphique prêt à afficher
     */
    public static PieChart construire(List<RepartitionStatut> donnees) {
        PieChart graphique = new PieChart();
        graphique.setAnimated(true);
        graphique.setLegendVisible(true);
        graphique.setStartAngle(90);
        graphique.setClockwise(true);
        graphique.setPrefSize(320, 280);
        graphique.setMinSize(220, 200);
        graphique.getStyleClass().add("chart-statuts");

        for (RepartitionStatut repartition : donnees) {
            if (repartition.nombreTaches() <= 0) {
                continue;
            }
            PieChart.Data part = new PieChart.Data(
                    libelleAvecPourcentage(repartition),
                    repartition.nombreTaches());
            preparerPart(part, repartition);
            graphique.getData().add(part);
        }
        return graphique;
    }

    /**
     * Attache à une part sa couleur fixe et son infobulle détaillée
     * (nombre de tâches et part en pourcentage du total). Le marqueur
     * « UserData » évite toute double installation lors des rafraîchissements.
     */
    private static void preparerPart(PieChart.Data part, RepartitionStatut repartition) {
        part.nodeProperty().addListener((observable, ancienNoeud, nouveauNoeud) -> {
            if (nouveauNoeud == null || Boolean.TRUE.equals(nouveauNoeud.getUserData())) {
                return;
            }
            nouveauNoeud.setUserData(Boolean.TRUE);
            String couleur = COULEURS_PAR_STATUT.getOrDefault(repartition.statut(), "#64748B");
            nouveauNoeud.setStyle("-fx-pie-color: " + couleur + ";");
            Tooltip.install(nouveauNoeud, new Tooltip(
                    repartition.statut()
                            + "\n" + repartition.nombreTaches() + " tâche(s)"
                            + "\n" + formaterPourcentage(repartition.pourcentage()) + " % du total"));
        });
    }

    /** Libellé de part incluant le pourcentage dynamique, format français. */
    private static String libelleAvecPourcentage(RepartitionStatut repartition) {
        return repartition.statut() + " — "
                + formaterPourcentage(repartition.pourcentage()) + " %";
    }

    /** Formate un pourcentage avec une décimale, séparateur décimal français. */
    private static String formaterPourcentage(double pourcentage) {
        return String.format(Locale.FRANCE, "%.1f", pourcentage);
    }
}