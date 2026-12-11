package com.chantier.view.chart;

import com.chantier.service.dto.RepartitionStatut;
import com.chantier.util.AppPreferences;
import com.chantier.util.I18n;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Tooltip;

import java.util.List;
import java.util.Map;

public final class PieChartStatutsTaches {

    private static final Map<String, String> COULEURS_DARK = Map.of(
            "À faire", "#3F3F48",
            "En cours", "#EC4899",
            "Terminée", "#34D399",
            "En retard", "#F87171");

    private static final Map<String, String> COULEURS_LIGHT = Map.of(
            "À faire", "#94A3B8",
            "En cours", "#DB2777",
            "Terminée", "#059669",
            "En retard", "#DC2626");

    private PieChartStatutsTaches() {
    }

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

    private static void preparerPart(PieChart.Data part, RepartitionStatut repartition) {
        part.nodeProperty().addListener((observable, ancienNoeud, nouveauNoeud) -> {
            if (nouveauNoeud == null || Boolean.TRUE.equals(nouveauNoeud.getUserData())) {
                return;
            }
            nouveauNoeud.setUserData(Boolean.TRUE);
            Map<String, String> palette = AppPreferences.isLightTheme() ? COULEURS_LIGHT : COULEURS_DARK;
            String couleur = palette.getOrDefault(repartition.statut(), "#64748B");
            nouveauNoeud.setStyle("-fx-pie-color: " + couleur + ";");
            Tooltip.install(nouveauNoeud, new Tooltip(
                    I18n.format("dashboard.chart.tasks.tooltip",
                            I18n.translateStatus(repartition.statut()),
                            repartition.nombreTaches(),
                            formaterPourcentage(repartition.pourcentage()))));
        });
    }

    private static String libelleAvecPourcentage(RepartitionStatut repartition) {
        return I18n.translateStatus(repartition.statut()) + " — "
                + formaterPourcentage(repartition.pourcentage()) + " %";
    }

    private static String formaterPourcentage(double pourcentage) {
        return String.format(I18n.locale(), "%.1f", pourcentage);
    }
}
