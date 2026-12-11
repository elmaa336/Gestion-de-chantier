package com.chantier.view.chart;

import com.chantier.service.dto.AvancementParChantier;
import com.chantier.util.AppPreferences;
import com.chantier.util.I18n;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Tooltip;

import java.util.List;

public final class BarreAvancementChantiers {

    private BarreAvancementChantiers() {
    }

    public static BarChart<String, Number> construire(List<AvancementParChantier> donnees) {
        CategoryAxis axeChantiers = new CategoryAxis();
        axeChantiers.setLabel(I18n.get("dashboard.chart.progress.xaxis"));

        NumberAxis axeTaux = new NumberAxis();
        axeTaux.setLabel(I18n.get("dashboard.chart.progress.yaxis"));
        axeTaux.setForceZeroInRange(false);
        axeTaux.setAutoRanging(false);
        axeTaux.setLowerBound(0);
        axeTaux.setUpperBound(100);

        BarChart<String, Number> graphique = new BarChart<>(axeChantiers, axeTaux);
        graphique.setAnimated(true);
        graphique.setLegendVisible(false);
        graphique.setCategoryGap(28);
        graphique.setBarGap(8);
        graphique.setPrefHeight(300);
        graphique.setMinHeight(240);
        graphique.getStyleClass().add("chart-avancement");

        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        serie.setName(I18n.get("dashboard.chart.progress.series"));

        for (AvancementParChantier donnee : donnees) {
            XYChart.Data<String, Number> barre =
                    new XYChart.Data<>(donnee.nomChantier(), donnee.tauxAvancement());
            preparerBarre(barre, donnee);
            serie.getData().add(barre);
        }

        graphique.getData().add(serie);
        return graphique;
    }

    private static void preparerBarre(XYChart.Data<String, Number> barre,
                                      AvancementParChantier donnee) {
        barre.nodeProperty().addListener((observable, ancienNoeud, nouveauNoeud) -> {
            if (nouveauNoeud == null || Boolean.TRUE.equals(nouveauNoeud.getUserData())) {
                return;
            }
            nouveauNoeud.setUserData(Boolean.TRUE);
            nouveauNoeud.setStyle("-fx-bar-fill: " + couleurPour(donnee.tauxAvancement()) + ";");
            Tooltip.install(nouveauNoeud, new Tooltip(
                    I18n.format("dashboard.chart.progress.tooltip",
                            donnee.nomChantier(),
                            donnee.tauxAvancement(),
                            mentionPour(donnee.tauxAvancement()))));
        });
    }

    private static String couleurPour(int taux) {
        if (taux < 30) {
            return AppPreferences.isLightTheme() ? "#94A3B8" : "#3F3F48";
        }
        if (taux <= 70) {
            return AppPreferences.isLightTheme() ? "#DB2777" : "#EC4899";
        }
        return AppPreferences.isLightTheme() ? "#059669" : "#34D399";
    }

    private static String mentionPour(int taux) {
        if (taux < 30) {
            return I18n.get("dashboard.chart.progress.stage_start");
        }
        return taux <= 70
                ? I18n.get("dashboard.chart.progress.stage_mid")
                : I18n.get("dashboard.chart.progress.stage_end");
    }
}
