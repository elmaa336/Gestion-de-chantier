package com.chantier.controller;

import com.chantier.dao.BudgetDAO;
import com.chantier.service.BudgetService;
import com.chantier.util.DatabaseConnection;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class BudgetController {
    @FXML private ComboBox<BudgetDAO.Option> chantierFilter, categorieFilter, fournisseurFilter;
    @FXML private DatePicker dateFrom, dateTo;
    @FXML private TextField amountFrom, amountTo, keywordField;
    @FXML private Label budgetTotalLabel, depensesTotalLabel, resteLabel, countLabel, statusLabel;
    @FXML private BarChart<String, Number> categoryChart, projectChart;
    @FXML private LineChart<String, Number> monthlyChart;
    @FXML private TableView<BudgetDAO.ExpenseRow> expenseTable;
    @FXML private TableColumn<BudgetDAO.ExpenseRow, Number> expenseIdCol;
    @FXML private TableColumn<BudgetDAO.ExpenseRow, String> expenseProjectCol, expenseCategoryCol,
            expenseSupplierCol, expenseLabelCol, expenseDateCol, invoiceCol;
    @FXML private TableColumn<BudgetDAO.ExpenseRow, BigDecimal> expenseAmountCol;
    @FXML private TableView<BudgetDAO.ProjectBudget> reportTable;
    @FXML private TableColumn<BudgetDAO.ProjectBudget, String> reportProjectCol;
    @FXML private TableColumn<BudgetDAO.ProjectBudget, BigDecimal> reportBudgetCol,
            reportSpentCol, reportRemainingCol;

    private BudgetService service;
    private List<BudgetDAO.ExpenseRow> currentRows = List.of();

    @FXML public void initialize() {
        configureTables();
        try {
           Connection connection = DatabaseConnection.getInstance().getConnection();
BudgetDAO dao = new BudgetDAO(connection);
service = new BudgetService(dao);

chantierFilter.setItems(FXCollections.observableArrayList(service.listChantiers()));
categorieFilter.setItems(FXCollections.observableArrayList(service.listCategories()));
fournisseurFilter.setItems(FXCollections.observableArrayList(service.listFournisseurs()));
            refreshDashboard();
            rechercher();
        } catch (Exception e) {
            showError("Impossible de charger le suivi budgétaire", e);
            statusLabel.setText("Connexion ou chargement de la base de données indisponible.");
        }
    }

    private void configureTables() {
        expenseIdCol.setCellValueFactory(v -> new ReadOnlyObjectWrapper<>(v.getValue().id()));
        expenseProjectCol.setCellValueFactory(v -> new ReadOnlyStringWrapper(v.getValue().chantier()));
        expenseCategoryCol.setCellValueFactory(v -> new ReadOnlyStringWrapper(v.getValue().categorie()));
        expenseSupplierCol.setCellValueFactory(v -> new ReadOnlyStringWrapper(v.getValue().fournisseur()));
        expenseLabelCol.setCellValueFactory(v -> new ReadOnlyStringWrapper(v.getValue().libelle()));
        expenseAmountCol.setCellValueFactory(v -> new ReadOnlyObjectWrapper<>(v.getValue().montant()));
        expenseDateCol.setCellValueFactory(v -> new ReadOnlyStringWrapper(String.valueOf(v.getValue().date())));
        invoiceCol.setCellValueFactory(v -> new ReadOnlyStringWrapper(v.getValue().facture()));

        reportProjectCol.setCellValueFactory(v -> new ReadOnlyStringWrapper(v.getValue().chantier()));
        reportBudgetCol.setCellValueFactory(v -> new ReadOnlyObjectWrapper<>(v.getValue().budget()));
        reportSpentCol.setCellValueFactory(v -> new ReadOnlyObjectWrapper<>(v.getValue().depenses()));
        reportRemainingCol.setCellValueFactory(v -> new ReadOnlyObjectWrapper<>(v.getValue().reste()));
    }

    @FXML private void rechercher() {
        if (service == null) return;
        try {
            if (dateFrom.getValue() != null && dateTo.getValue() != null
                    && dateFrom.getValue().isAfter(dateTo.getValue())) {
                throw new IllegalArgumentException("La date de début doit précéder la date de fin.");
            }
            BigDecimal min = parseAmount(amountFrom.getText(), "Montant minimum");
            BigDecimal max = parseAmount(amountTo.getText(), "Montant maximum");
            if (min != null && max != null && min.compareTo(max) > 0)
                throw new IllegalArgumentException("Le montant minimum dépasse le montant maximum.");

            currentRows = service.rechercher(id(chantierFilter), id(categorieFilter), id(fournisseurFilter),
                    dateFrom.getValue(), dateTo.getValue(), min, max, keywordField.getText());
            expenseTable.setItems(FXCollections.observableArrayList(currentRows));
            statusLabel.setText(currentRows.size() + " dépense(s) trouvée(s).");
            refreshSummary();
            refreshCharts();
        } catch (IllegalArgumentException e) {
            showMessage(Alert.AlertType.WARNING, "Critères de recherche", e.getMessage());
        } catch (SQLException e) {
            showError("Erreur pendant la recherche", e);
        }
    }

    @FXML private void reinitialiser() {
        chantierFilter.setValue(null); categorieFilter.setValue(null); fournisseurFilter.setValue(null);
        dateFrom.setValue(null); dateTo.setValue(null); amountFrom.clear(); amountTo.clear(); keywordField.clear();
        rechercher();
    }

    @FXML private void actualiser() {
        try {
           chantierFilter.setItems(FXCollections.observableArrayList(service.listChantiers()));
categorieFilter.setItems(FXCollections.observableArrayList(service.listCategories()));
fournisseurFilter.setItems(FXCollections.observableArrayList(service.listFournisseurs()));
            refreshDashboard(); rechercher();
        } catch (SQLException e) { showError("Actualisation impossible", e); }
    }

    private void refreshDashboard() throws SQLException {
       reportTable.setItems(FXCollections.observableArrayList(service.budgetsParChantier()));
        refreshSummary();
        refreshCharts();
    }

    /** Les indicateurs suivent le chantier sélectionné dans les filtres. */
    private void refreshSummary() throws SQLException {
        BudgetDAO.FinancialSummary s = service.resume(id(chantierFilter));
        budgetTotalLabel.setText(money(s.budgetTotal()) + " DH");
        depensesTotalLabel.setText(money(s.depensesTotales()) + " DH");
        resteLabel.setText(money(s.reste()) + " DH");
        countLabel.setText(Long.toString(s.nombreDepenses()));
    }

    private void refreshCharts() {
        if (service == null) return;
        try {
            Integer selectedProject = id(chantierFilter);
            categoryChart.getData().clear();
            XYChart.Series<String, Number> categories = new XYChart.Series<>();
            categories.setName("Dépenses réelles");
            for (BudgetDAO.CategoryTotal row : service.totauxParCategorie(selectedProject))
                categories.getData().add(new XYChart.Data<>(row.categorie(), row.total()));
            categoryChart.getData().add(categories);

           monthlyChart.getData().clear();
XYChart.Series<String, Number> months = new XYChart.Series<>();
months.setName("Dépenses mensuelles");

for (BudgetDAO.MonthlyTotal row : service.totauxMensuels(selectedProject)) {
    months.getData().add(new XYChart.Data<>(row.mois(), row.total()));
}

monthlyChart.getData().add(months);

            projectChart.getData().clear();
            XYChart.Series<String, Number> budgets = new XYChart.Series<>(); budgets.setName("Budget prévisionnel");
            XYChart.Series<String, Number> spent = new XYChart.Series<>(); spent.setName("Dépenses réelles");
            for (BudgetDAO.ProjectBudget row : service.budgetsParChantier()) {
                if (selectedProject == null || selectedProject == row.idChantier()) {
                    budgets.getData().add(new XYChart.Data<>(row.chantier(), row.budget()));
                    spent.getData().add(new XYChart.Data<>(row.chantier(), row.depenses()));
                }
            }
            projectChart.getData().addAll(budgets, spent);
        } catch (SQLException e) { statusLabel.setText("Graphiques indisponibles : " + e.getMessage()); }
    }

    @FXML private void exporterRapport() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Exporter le rapport financier");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichier CSV", "*.csv"));
        chooser.setInitialFileName("rapport_financier_chantiers.csv");
        File file = chooser.showSaveDialog(expenseTable.getScene().getWindow());
        if (file == null) return;
        StringBuilder csv = new StringBuilder("RAPPORT FINANCIER PAR CHANTIER\n");
        csv.append("Chantier;Budget prévisionnel;Dépenses réelles;Reste;Statut\n");
        try {
            for (BudgetDAO.ProjectBudget r : service.budgetsParChantier()) {
                csv.append(csv(r.chantier())).append(';').append(r.budget()).append(';')
                        .append(r.depenses()).append(';').append(r.reste()).append(';')
                        .append(r.reste().signum() < 0 ? "Dépassement budgétaire" : "Dans le budget").append('\n');
            }
            csv.append("\nDETAIL DES DEPENSES ET REFERENCES DE FACTURES\n");
            csv.append("ID;Chantier;Catégorie;Fournisseur;Libellé;Montant;Date;Référence facture\n");
            for (BudgetDAO.ExpenseRow row : currentRows) {
                csv.append(row.id()).append(';').append(csv(row.chantier())).append(';')
                        .append(csv(row.categorie())).append(';').append(csv(row.fournisseur())).append(';')
                        .append(csv(row.libelle())).append(';').append(row.montant()).append(';')
                        .append(row.date()).append(';').append(csv(row.facture())).append('\n');
            }
            Files.writeString(file.toPath(), "\uFEFF" + csv, StandardCharsets.UTF_8);
            showMessage(Alert.AlertType.INFORMATION, "Export terminé", "Le rapport financier a été exporté.");
        } catch (Exception e) { showError("Export impossible", e); }
    }

    private static String csv(String value) { return "\"" + (value == null ? "" : value.replace("\"", "\"\"")) + "\""; }
    private static Integer id(ComboBox<BudgetDAO.Option> box) { return box.getValue() == null ? null : box.getValue().id(); }
    private static BigDecimal parseAmount(String value, String label) {
        if (value == null || value.isBlank()) return null;
        try {
            BigDecimal result = new BigDecimal(value.trim().replace(',', '.'));
            if (result.signum() < 0) throw new NumberFormatException();
            return result;
        } catch (NumberFormatException e) { throw new IllegalArgumentException(label + " doit être un nombre positif ou nul."); }
    }
    private static String money(BigDecimal value) { return value == null ? "0.00" : value.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(); }
    private void showError(String title, Exception e) { showMessage(Alert.AlertType.ERROR, title, e.getMessage()); }
    private void showMessage(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type); alert.setTitle(title); alert.setHeaderText(null);
        alert.setContentText(message == null ? "Une erreur inconnue est survenue." : message); alert.showAndWait();
    }
}
