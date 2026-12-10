package com.chantier.controller;

import com.chantier.model.ChantierSynthese;
import com.chantier.service.RapportService;
import com.chantier.util.DatabaseException;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.awt.Desktop;

/** Controller for the live global reports screen. */
public class RapportController {
    @FXML private ComboBox<String> statusFilter;
    @FXML private DatePicker startDateFilter;
    @FXML private DatePicker endDateFilter;
    @FXML private Label totalSitesValue;
    @FXML private Label activeSitesValue;
    @FXML private Label completedSitesValue;
    @FXML private Label workersValue;
    @FXML private Label materialsValue;
    @FXML private Label lowStockValue;
    @FXML private Label expensesValue;
    @FXML private Label budgetValue;
    @FXML private Label feedbackLabel;
    @FXML private TextField searchField;
    @FXML private TableView<ChantierSynthese> synthesisTable;
    @FXML private TableColumn<ChantierSynthese, String> siteColumn;
    @FXML private TableColumn<ChantierSynthese, String> statusColumn;
    @FXML private TableColumn<ChantierSynthese, Long> workersColumn;
    @FXML private TableColumn<ChantierSynthese, BigDecimal> expensesColumn;
    @FXML private TableColumn<ChantierSynthese, BigDecimal> budgetColumn;
    @FXML private TableColumn<ChantierSynthese, BigDecimal> remainingColumn;
    @FXML private TableColumn<ChantierSynthese, Double> progressColumn;
    @FXML private TableColumn<ChantierSynthese, Double> budgetUsageColumn;
    private final ObservableList<ChantierSynthese> rows = FXCollections.observableArrayList();
    private FilteredList<ChantierSynthese> filteredRows;
    private long totalMaterials;
    private long lowStockMaterials;
    private boolean suppressFilters;

    private final RapportService rapportService = new RapportService();
    private final NumberFormat money = NumberFormat.getCurrencyInstance(Locale.FRANCE);

    @FXML private void initialize() {
        statusFilter.setItems(FXCollections.observableArrayList("Tous", "En cours", "Terminé"));
        statusFilter.getSelectionModel().selectFirst();
        filteredRows = new FilteredList<>(rows, item -> true);
        SortedList<ChantierSynthese> sorted = new SortedList<>(filteredRows);
        sorted.comparatorProperty().bind(synthesisTable.comparatorProperty());
        synthesisTable.setItems(sorted);
        filteredRows.addListener((javafx.collections.ListChangeListener<ChantierSynthese>) change -> updateVisibleKpis());
        searchField.textProperty().addListener((obs, oldValue, newValue) -> applySearch());
        statusFilter.valueProperty().addListener((obs, oldValue, newValue) -> { if (!suppressFilters) refresh(); });
        startDateFilter.valueProperty().addListener((obs, oldValue, newValue) -> { if (!suppressFilters) refresh(); });
        endDateFilter.valueProperty().addListener((obs, oldValue, newValue) -> { if (!suppressFilters) refresh(); });
        siteColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().nom()));
        statusColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().etat()));
        workersColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().ouvriersAffectes()));
        expensesColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().depenses()));
        budgetColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().budget()));
        remainingColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().budgetRestant()));
        progressColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().avancement()));
        budgetUsageColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().budgetConsommePourcentage()));
        expensesColumn.setCellFactory(column -> new MoneyCell());
        budgetColumn.setCellFactory(column -> new MoneyCell());
        remainingColumn.setCellFactory(column -> new MoneyCell());
        progressColumn.setCellFactory(column -> new javafx.scene.control.TableCell<>() {
            @Override protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : String.format(Locale.FRENCH, "%.0f %%", value));
            }
        });
        budgetUsageColumn.setCellFactory(column -> new javafx.scene.control.TableCell<>() {
            @Override protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : String.format(Locale.FRENCH, "%.1f %%", value));
            }
        });
        TableContextMenuSupport.install(synthesisTable,
                site -> ToastNotification.show(synthesisTable, site.nom() + " · " + site.etat()
                        + " · " + site.ouvriersAffectes() + " ouvrier(s) · " + money.format(site.depenses())
                        + " / " + money.format(site.budget()) + " · Avancement " + site.avancement() + " %"),
                site -> { }, site -> { }, () -> false, () -> false);
        refresh();
    }

    @FXML private void applyFilters() { refresh(); }

    @FXML private void resetFilters() {
        suppressFilters = true;
        statusFilter.getSelectionModel().selectFirst();
        startDateFilter.setValue(null);
        endDateFilter.setValue(null);
        searchField.clear();
        suppressFilters = false;
        refresh();
    }

    @FXML private void refreshNow() {
        refresh();
        if (feedbackLabel.getStyleClass().contains("feedback-danger")) return;
        ToastNotification.show(synthesisTable, "Rapports actualisés.");
    }

    private void refresh() {
        LocalDate debut = startDateFilter.getValue();
        LocalDate fin = endDateFilter.getValue();
        try {
            var report = rapportService.charger(statusFilter.getValue(), debut, fin);
            var global = report.global();
            totalMaterials = global.totalMateriaux();
            lowStockMaterials = global.materiauxStockBas();
            rows.setAll(report.chantiers());
            applySearch();
            updateVisibleKpis();
            feedbackLabel.setText(filteredRows.size() + " chantier(s) affiché(s)");
            feedbackLabel.getStyleClass().remove("feedback-danger");
        } catch (IllegalArgumentException e) {
            feedbackLabel.setText(e.getMessage());
            feedbackLabel.getStyleClass().add("feedback-danger");
        } catch (DatabaseException | RuntimeException e) {
            feedbackLabel.setText("Chargement impossible : " + e.getMessage());
            feedbackLabel.getStyleClass().add("feedback-danger");
        }
    }

    @FXML private void exportCsv() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Exporter la synthèse CSV");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichier CSV", "*.csv"));
        chooser.setInitialFileName("synthese-chantiers.csv");
        Window owner = synthesisTable.getScene() == null ? null : synthesisTable.getScene().getWindow();
        var file = chooser.showSaveDialog(owner);
        if (file == null) return;
        try {
            List<String> lines = new java.util.ArrayList<>();
            lines.add("Indicateur;Valeur");
            lines.add(csv("Nombre de chantiers") + ";" + totalSitesValue.getText());
            lines.add(csv("Chantiers actifs") + ";" + activeSitesValue.getText());
            lines.add(csv("Chantiers terminés") + ";" + completedSitesValue.getText());
            lines.add(csv("Ouvriers") + ";" + workersValue.getText());
            lines.add(csv("Articles matériaux") + ";" + materialsValue.getText());
            lines.add(csv("Stocks bas") + ";" + lowStockValue.getText());
            lines.add(csv("Dépenses") + ";" + expensesValue.getText());
            lines.add(csv("Budget total") + ";" + budgetValue.getText());
            lines.add("");
            lines.add("Chantier;État;Ouvriers affectés;Dépenses;Budget;Budget restant;Budget consommé (%);Avancement (%)");
            for (ChantierSynthese site : synthesisTable.getItems()) {
                lines.add(String.join(";", csv(site.nom()), csv(site.etat()), Long.toString(site.ouvriersAffectes()),
                        csv(money.format(site.depenses())), csv(money.format(site.budget())),
                        csv(money.format(site.budgetRestant())),
                        String.format(Locale.ROOT, "%.1f", site.budgetConsommePourcentage()),
                        String.format(Locale.ROOT, "%.1f", site.avancement())));
            }
            Files.writeString(file.toPath(), "\uFEFF" + String.join("\r\n", lines), StandardCharsets.UTF_8);
            ToastNotification.show(synthesisTable, "Export CSV terminé · " + file.getAbsolutePath(), "Ouvrir", () -> {
                try {
                    if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(file);
                    else feedbackLabel.setText(file.getAbsolutePath());
                } catch (IOException | UnsupportedOperationException e) {
                    feedbackLabel.setText("Fichier enregistré : " + file.getAbsolutePath());
                }
            });
            feedbackLabel.setText("Export CSV enregistré : " + file.getAbsolutePath());
            feedbackLabel.getStyleClass().remove("feedback-danger");
        } catch (IOException e) {
            feedbackLabel.setText("Export impossible : " + e.getMessage());
            feedbackLabel.getStyleClass().add("feedback-danger");
        }
    }

    private void applySearch() {
        if (filteredRows == null) return;
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        filteredRows.setPredicate(site -> query.isEmpty()
                || (site.nom() != null && site.nom().toLowerCase(Locale.ROOT).contains(query))
                || (site.etat() != null && site.etat().toLowerCase(Locale.ROOT).contains(query)));
        updateVisibleKpis();
        if (feedbackLabel != null && !feedbackLabel.getStyleClass().contains("feedback-danger")) {
            feedbackLabel.setText(filteredRows.size() + " chantier(s) affiché(s)");
        }
    }

    private void updateVisibleKpis() {
        if (filteredRows == null || totalSitesValue == null) return;
        long active = filteredRows.stream().filter(site -> site.etat() != null
                && site.etat().trim().equalsIgnoreCase("En cours")).count();
        long completed = filteredRows.stream().filter(site -> site.etat() != null
                && site.etat().trim().toLowerCase(Locale.ROOT).startsWith("termin")).count();
        long workers = filteredRows.stream().mapToLong(ChantierSynthese::ouvriersAffectes).sum();
        BigDecimal expenses = filteredRows.stream().map(ChantierSynthese::depenses).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal budget = filteredRows.stream().map(ChantierSynthese::budget).reduce(BigDecimal.ZERO, BigDecimal::add);
        totalSitesValue.setText(Long.toString(filteredRows.size()));
        activeSitesValue.setText(Long.toString(active));
        completedSitesValue.setText(Long.toString(completed));
        workersValue.setText(Long.toString(workers));
        materialsValue.setText(Long.toString(totalMaterials));
        lowStockValue.setText(Long.toString(lowStockMaterials));
        expensesValue.setText(money.format(expenses));
        budgetValue.setText(money.format(budget));
    }

    private static String csv(String value) {
        String safe = value == null ? "" : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private final class MoneyCell extends javafx.scene.control.TableCell<ChantierSynthese, BigDecimal> {
        @Override protected void updateItem(BigDecimal value, boolean empty) {
            super.updateItem(value, empty);
            setText(empty || value == null ? null : money.format(value));
        }
    }
}
