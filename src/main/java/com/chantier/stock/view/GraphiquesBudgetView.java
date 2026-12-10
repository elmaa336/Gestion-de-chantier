package com.chantier.stock.view;

import com.chantier.stock.model.Budget;
import com.chantier.stock.model.Depense;
import com.chantier.stock.service.StatistiquesStockBudget;
import com.chantier.stock.service.StatistiquesStockBudget.MontantCategorie;
import com.chantier.stock.service.StatistiquesStockBudget.MontantMois;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.Chart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Analyses du budget du chantier actuellement choisi, sans requête SQL supplémentaire. */
public final class GraphiquesBudgetView extends VBox {
    private final PieChart categories = new PieChart();
    private final BarChart<String, Number> mois = new BarChart<>(new CategoryAxis(), new NumberAxis());
    private final Label videCategories = Ui.sousTitre("Aucune dépense pour ce chantier.");
    private final Label videMois = Ui.sousTitre("Aucune dépense mensuelle à afficher.");
    private final Label consommation = Ui.sousTitre("Budget consommé : 0 %");
    private final ProgressBar progression = new ProgressBar(0);
    private static final DateTimeFormatter FORMAT_MOIS = DateTimeFormatter.ofPattern("MM/yyyy");

    public GraphiquesBudgetView() {
        getStyleClass().add("stock-stats-root");
        setSpacing(12);
        installerCss();
        categories.setAnimated(false);
        categories.setLabelsVisible(false);
        categories.setLegendVisible(true);
        categories.setPrefHeight(290);
        mois.setAnimated(false);
        mois.setLegendVisible(false);
        mois.setPrefHeight(290);
        ((NumberAxis) mois.getYAxis()).setLabel("Dépenses (DH)");
        ((CategoryAxis) mois.getXAxis()).setLabel("Mois");
        progression.setMaxWidth(Double.MAX_VALUE);
        progression.getStyleClass().add("stock-budget-progress");
        VBox bilan = new VBox(8, consommation, progression);
        HBox graphiques = new HBox(14,
                carte("Répartition des dépenses par catégorie", categories, videCategories),
                carte("6 derniers mois avec dépenses (DH)", mois, videMois));
        graphiques.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));
        getChildren().addAll(bilan, graphiques);
        actualiser(List.of(), new Budget(BigDecimal.ZERO, BigDecimal.ZERO), Map.of());
    }

    public void actualiser(List<Depense> depenses, Budget budget, Map<Integer, String> nomsCategories) {
        BigDecimal taux = budget.tauxConsomme();
        consommation.setText("Budget consommé : " + taux.stripTrailingZeros().toPlainString() + " %"
                + (budget.depasse() ? "  ·  Dépassement de " + dh(budget.depenses().subtract(budget.prevu())) + " DH" : ""));
        progression.setProgress(Math.max(0, Math.min(1, taux.doubleValue() / 100)));

        List<MontantCategorie> sommes = StatistiquesStockBudget.depensesParCategorie(depenses, nomsCategories);
        basculer(categories, videCategories, !sommes.isEmpty());
        if (sommes.isEmpty()) categories.getData().clear();
        else {
            var parts = FXCollections.<PieChart.Data>observableArrayList();
            for (MontantCategorie c : sommes) {
                PieChart.Data part = new PieChart.Data(c.libelle(), c.montant().doubleValue());
                part.nodeProperty().addListener((obs, avant, noeud) -> {
                    if (noeud != null) Tooltip.install(noeud,
                            new Tooltip(c.libelle() + " : " + dh(c.montant()) + " DH"));
                });
                parts.add(part);
            }
            categories.setData(parts);
        }

        List<MontantMois> derniersMois = StatistiquesStockBudget.depensesParMois(depenses, 6);
        basculer(mois, videMois, !derniersMois.isEmpty());
        mois.getData().clear();
        if (!derniersMois.isEmpty()) {
            XYChart.Series<String, Number> serie = new XYChart.Series<>();
            for (MontantMois m : derniersMois) {
                String etiquette = m.mois().format(FORMAT_MOIS);
                XYChart.Data<String, Number> barre = new XYChart.Data<>(etiquette, m.montant().doubleValue());
                barre.nodeProperty().addListener((obs, avant, noeud) -> {
                    if (noeud != null) Tooltip.install(noeud,
                            new Tooltip(etiquette + " : " + dh(m.montant()) + " DH"));
                });
                serie.getData().add(barre);
            }
            mois.getData().add(serie);
        }
    }

    private VBox carte(String titre, Chart graphique, Label vide) {
        Label nom = new Label(titre);
        nom.getStyleClass().add("section-title");
        StackPane espace = new StackPane(graphique, vide);
        espace.setAlignment(Pos.CENTER);
        espace.setMinHeight(280);
        VBox.setVgrow(espace, Priority.ALWAYS);
        VBox carte = new VBox(10, nom, espace);
        carte.getStyleClass().add("stock-graph-card");
        carte.setMinWidth(0);
        carte.setMaxWidth(Double.MAX_VALUE);
        return carte;
    }

    private void basculer(Node graphique, Node message, boolean afficher) {
        graphique.setVisible(afficher);
        graphique.setManaged(afficher);
        message.setVisible(!afficher);
        message.setManaged(!afficher);
    }

    private String dh(BigDecimal montant) {
        return NumberFormat.getNumberInstance(Locale.FRANCE).format(montant);
    }

    private void installerCss() {
        var css = getClass().getResource("/css/stock-statistiques.css");
        if (css != null) getStylesheets().add(css.toExternalForm());
    }
}
