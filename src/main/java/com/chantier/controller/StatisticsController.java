
package com.chantier.controller;

import com.chantier.dao.OuvrierDAO;
import com.chantier.dao.PointageDAO;
import com.chantier.util.DatabaseConnection;

import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;

public class StatisticsController {

    @FXML
    private BarChart<String, Number> qualificationChart;

    @FXML
    private BarChart<String, Number> pointageChart;

    @FXML
    private BarChart<String, Number> chantierChart;

    private final OuvrierDAO ouvrierDAO = new OuvrierDAO();
    private final PointageDAO pointageDAO = new PointageDAO();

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

        try (Connection connection =
                     DatabaseConnection.getInstance().getConnection()) {

            Map<String, Integer> statistiques =
                    ouvrierDAO.statistiquesParQualification(connection);

            statistiques.forEach((qualification, total) ->
                    series.getData().add(
                            new XYChart.Data<>(qualification, total)
                    )
            );

            qualificationChart.getData().add(series);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void chargerStatistiquesPointage() {
        pointageChart.getData().clear();

        XYChart.Series<String, Number> series =
                new XYChart.Series<>();

        series.setName("Nombre de pointages");

        try (Connection connection =
                     DatabaseConnection.getInstance().getConnection()) {

            Map<String, Integer> statistiques =
                    pointageDAO.statistiquesParStatut(connection);

            statistiques.forEach((statut, total) ->
                    series.getData().add(
                            new XYChart.Data<>(statut, total)
                    )
            );

            pointageChart.getData().add(series);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void chargerStatistiquesChantier() {
        chantierChart.getData().clear();

        XYChart.Series<String, Number> series =
                new XYChart.Series<>();

        series.setName("Ouvriers affectés");

        try (Connection connection =
                     DatabaseConnection.getInstance().getConnection()) {

            Map<String, Integer> statistiques =
                    ouvrierDAO.statistiquesParChantier(connection);

            statistiques.forEach((chantier, total) ->
                    series.getData().add(
                            new XYChart.Data<>(chantier, total)
                    )
            );

            chantierChart.getData().add(series);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
