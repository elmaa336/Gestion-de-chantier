
package com.chantier.controller;

import com.chantier.service.StatistiquesService;
import com.chantier.util.DatabaseException;

import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;

import java.util.Map;

public class StatisticsController {

    @FXML
    private BarChart<String, Number> qualificationChart;

    @FXML
    private BarChart<String, Number> pointageChart;

    @FXML
    private BarChart<String, Number> chantierChart;

    private final StatistiquesService statistiquesService = new StatistiquesService();

    @FXML
    public void initialize() {
        chargerStatistiques();
        chargerStatistiquesPointage();
        chargerStatistiquesChantier();
    }

    private void chargerStatistiques() {
        qualificationChart.getData().clear();

        XYChart.Series<String, Number> series =
                new XYChart.Series<>();

        series.setName("Nombre d'ouvriers");

        try {
            Map<String, Integer> statistiques =
                    statistiquesService.statistiquesParQualification();

            statistiques.forEach((qualification, total) ->
                    series.getData().add(
                            new XYChart.Data<>(qualification, total)
                    )
            );

            qualificationChart.getData().add(series);

        } catch (DatabaseException e) {
            afficherErreur("Chargement des statistiques par qualification", e);
        }
    }

    private void chargerStatistiquesPointage() {
        pointageChart.getData().clear();

        XYChart.Series<String, Number> series =
                new XYChart.Series<>();

        series.setName("Nombre de pointages");

        try {
            Map<String, Integer> statistiques =
                    statistiquesService.statistiquesPointagesParStatut();

            statistiques.forEach((statut, total) ->
                    series.getData().add(
                            new XYChart.Data<>(statut, total)
                    )
            );

            pointageChart.getData().add(series);

        } catch (DatabaseException e) {
            afficherErreur("Chargement des statistiques de pointage", e);
        }
    }

    private void chargerStatistiquesChantier() {
        chantierChart.getData().clear();

        XYChart.Series<String, Number> series =
                new XYChart.Series<>();

        series.setName("Ouvriers affectés");

        try {
            Map<String, Integer> statistiques =
                    statistiquesService.statistiquesParChantier();

            statistiques.forEach((chantier, total) ->
                    series.getData().add(
                            new XYChart.Data<>(chantier, total)
                    )
            );

            chantierChart.getData().add(series);

        } catch (DatabaseException e) {
            afficherErreur("Chargement des statistiques par chantier", e);
        }
    }

    private void afficherErreur(String titre, DatabaseException exception) {
        new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.ERROR,
                titre + " : " + exception.getMessage()
        ).showAndWait();
    }
}
