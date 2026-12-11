package com.chantier.controller;

import com.chantier.service.StatistiquesService;
import com.chantier.util.AppExecutors;
import com.chantier.util.DatabaseException;
import com.chantier.util.I18n;
import com.chantier.view.TableContextMenuSupport;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;

import java.util.Map;

public class StatisticsController {

    @FXML
    private BarChart<String, Number> qualificationChart;

    @FXML
    private BarChart<String, Number> pointageChart;

    @FXML
    private BarChart<String, Number> chantierChart;

    private final StatistiquesService statistiquesService = new StatistiquesService();

    private record StatsPayload(
            Map<String, Integer> parQualification,
            Map<String, Integer> parPointage,
            Map<String, Integer> parChantier) { }

    @FXML
    public void initialize() {
        chargerToutesLesStatistiques();
    }

    private void chargerToutesLesStatistiques() {
        qualificationChart.getData().clear();
        pointageChart.getData().clear();
        chantierChart.getData().clear();

        Task<StatsPayload> task = new Task<>() {
            @Override
            protected StatsPayload call() throws DatabaseException {
                return new StatsPayload(
                        statistiquesService.statistiquesParQualification(),
                        statistiquesService.statistiquesPointagesParStatut(),
                        statistiquesService.statistiquesParChantier()
                );
            }
        };

        task.setOnSucceeded(event -> {
            if (qualificationChart.getScene() == null) {
                return;
            }
            StatsPayload payload = task.getValue();
            if (payload == null) {
                return;
            }
            remplirQualification(payload.parQualification());
            remplirPointage(payload.parPointage());
            remplirChantier(payload.parChantier());
        });

        task.setOnFailed(event -> {
            if (qualificationChart.getScene() == null) {
                return;
            }
            Throwable exception = task.getException();
            String message = exception == null || exception.getMessage() == null
                    ? I18n.get("dashboard.chart.error_unknown")
                    : exception.getMessage();
            afficherErreur(I18n.get("stats.chart.qual.err"), message);
        });

        AppExecutors.submit(task);
    }

    private void remplirQualification(Map<String, Integer> statistiques) {
        qualificationChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(I18n.get("stats.chart.qual.series"));
        statistiques.forEach((qualification, total) ->
                series.getData().add(new XYChart.Data<>(qualification, total)));
        qualificationChart.getData().add(series);
    }

    private void remplirPointage(Map<String, Integer> statistiques) {
        pointageChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(I18n.get("stats.chart.pointage.series"));
        statistiques.forEach((statut, total) ->
                series.getData().add(new XYChart.Data<>(I18n.translateStatus(statut), total)));
        pointageChart.getData().add(series);
    }

    private void remplirChantier(Map<String, Integer> statistiques) {
        chantierChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(I18n.get("stats.chart.chantier.series"));
        statistiques.forEach((chantier, total) ->
                series.getData().add(new XYChart.Data<>(chantier, total)));
        chantierChart.getData().add(series);
    }

    private void afficherErreur(String titre, String detail) {
        Alert alert = new Alert(Alert.AlertType.ERROR, titre + " : " + detail);
        alert.setTitle(I18n.get("common.error"));
        alert.setHeaderText(titre);
        TableContextMenuSupport.styleDialog(alert);
        alert.showAndWait();
    }
}
