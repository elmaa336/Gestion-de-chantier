package com.chantier.controller;

import com.chantier.model.ChantierSynthese;
import com.chantier.service.RapportService;
import com.chantier.util.DatabaseException;
import com.chantier.util.I18n;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.awt.Desktop;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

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

    @FXML private void initialize() {
        I18n.configureStatusCombo(statusFilter);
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
        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : I18n.translateStatus(value));
            }
        });
        workersColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().ouvriersAffectes()));
        expensesColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().depenses()));
        budgetColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().budget()));
        remainingColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().budgetRestant()));
        progressColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().avancement()));
        budgetUsageColumn.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().budgetConsommePourcentage()));
        expensesColumn.setCellFactory(column -> new MoneyCell());
        budgetColumn.setCellFactory(column -> new MoneyCell());
        remainingColumn.setCellFactory(column -> new MoneyCell());
        progressColumn.setCellFactory(column -> new TableCell<>() {
            @Override protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : String.format(I18n.locale(), "%.0f %%", value));
            }
        });
        budgetUsageColumn.setCellFactory(column -> new TableCell<>() {
            @Override protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : String.format(I18n.locale(), "%.1f %%", value));
            }
        });
        TableContextMenuSupport.install(synthesisTable,
                site -> ToastNotification.show(synthesisTable, I18n.format("rapports.details",
                        site.nom(),
                        I18n.translateStatus(site.etat()),
                        site.ouvriersAffectes(),
                        I18n.formatDecimalMoney(site.depenses()),
                        I18n.formatDecimalMoney(site.budget()),
                        String.format(I18n.locale(), "%.0f", site.avancement()))),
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
        ToastNotification.show(synthesisTable, I18n.get("rapports.toast.refreshed"));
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
            feedbackLabel.setText(I18n.format("rapports.count", filteredRows.size()));
            feedbackLabel.getStyleClass().remove("feedback-danger");
        } catch (IllegalArgumentException e) {
            feedbackLabel.setText(e.getMessage());
            feedbackLabel.getStyleClass().add("feedback-danger");
        } catch (DatabaseException | RuntimeException e) {
            feedbackLabel.setText(I18n.format("rapports.error.load", e.getMessage()));
            feedbackLabel.getStyleClass().add("feedback-danger");
        }
    }

    @FXML private void exportCsv() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(I18n.get("rapports.csv.title"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(I18n.get("rapports.csv.filter"), "*.csv"));
        chooser.setInitialFileName(I18n.get("rapports.csv.filename"));
        Window owner = synthesisTable.getScene() == null ? null : synthesisTable.getScene().getWindow();
        var file = chooser.showSaveDialog(owner);
        if (file == null) return;
        try {
            List<String> lines = new java.util.ArrayList<>();
            lines.add(I18n.get("rapports.csv.header_ind"));
            lines.add(csv(I18n.get("rapports.csv.total_sites")) + ";" + totalSitesValue.getText());
            lines.add(csv(I18n.get("rapports.csv.active_sites")) + ";" + activeSitesValue.getText());
            lines.add(csv(I18n.get("rapports.csv.completed_sites")) + ";" + completedSitesValue.getText());
            lines.add(csv(I18n.get("rapports.csv.workers")) + ";" + workersValue.getText());
            lines.add(csv(I18n.get("rapports.csv.materials")) + ";" + materialsValue.getText());
            lines.add(csv(I18n.get("rapports.csv.low_stock")) + ";" + lowStockValue.getText());
            lines.add(csv(I18n.get("rapports.csv.expenses")) + ";" + expensesValue.getText());
            lines.add(csv(I18n.get("rapports.csv.budget")) + ";" + budgetValue.getText());
            lines.add("");
            lines.add(I18n.get("rapports.csv.table_header"));
            for (ChantierSynthese site : synthesisTable.getItems()) {
                lines.add(String.join(";",
                        csv(site.nom()),
                        csv(I18n.translateStatus(site.etat())),
                        Long.toString(site.ouvriersAffectes()),
                        csv(I18n.formatDecimalMoney(site.depenses())),
                        csv(I18n.formatDecimalMoney(site.budget())),
                        csv(I18n.formatDecimalMoney(site.budgetRestant())),
                        String.format(Locale.ROOT, "%.1f", site.budgetConsommePourcentage()),
                        String.format(Locale.ROOT, "%.1f", site.avancement())));
            }
            Files.writeString(file.toPath(), "\uFEFF" + String.join("\r\n", lines), StandardCharsets.UTF_8);
            ToastNotification.show(
                    synthesisTable,
                    I18n.format("rapports.csv.done", file.getAbsolutePath()),
                    I18n.get("rapports.csv.open"),
                    () -> {
                        try {
                            if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(file);
                            else feedbackLabel.setText(file.getAbsolutePath());
                        } catch (IOException | UnsupportedOperationException e) {
                            feedbackLabel.setText(I18n.format("rapports.csv.saved", file.getAbsolutePath()));
                        }
                    });
            feedbackLabel.setText(I18n.format("rapports.csv.saved", file.getAbsolutePath()));
            feedbackLabel.getStyleClass().remove("feedback-danger");
        } catch (IOException e) {
            feedbackLabel.setText(I18n.format("rapports.csv.error", e.getMessage()));
            feedbackLabel.getStyleClass().add("feedback-danger");
        }
    }

    private void applySearch() {
        if (filteredRows == null) return;
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        filteredRows.setPredicate(site -> query.isEmpty()
                || (site.nom() != null && site.nom().toLowerCase(Locale.ROOT).contains(query))
                || (site.etat() != null && (site.etat().toLowerCase(Locale.ROOT).contains(query)
                        || I18n.translateStatus(site.etat()).toLowerCase(Locale.ROOT).contains(query))));
        updateVisibleKpis();
        if (feedbackLabel != null && !feedbackLabel.getStyleClass().contains("feedback-danger")) {
            feedbackLabel.setText(I18n.format("rapports.count", filteredRows.size()));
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
        expensesValue.setText(I18n.formatDecimalMoney(expenses));
        budgetValue.setText(I18n.formatDecimalMoney(budget));
    }

    private static String csv(String value) {
        String safe = value == null ? "" : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private static final class MoneyCell extends TableCell<ChantierSynthese, BigDecimal> {
        @Override protected void updateItem(BigDecimal value, boolean empty) {
            super.updateItem(value, empty);
            setText(empty || value == null ? null : I18n.formatDecimalMoney(value));
        }
    }
}
