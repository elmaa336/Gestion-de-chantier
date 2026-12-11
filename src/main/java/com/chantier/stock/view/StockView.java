package com.chantier.stock.view;

import com.chantier.model.Utilisateur;
import com.chantier.stock.controller.StockController;
import com.chantier.stock.model.Choix;
import com.chantier.stock.model.Materiau;
import com.chantier.stock.model.MouvementStock;
import com.chantier.stock.service.FiltresStock;
import com.chantier.stock.service.StatistiquesStock;
import com.chantier.util.I18n;
import com.chantier.util.SessionManager;
import com.chantier.util.UserSession;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Page de stock intégrée avec le CSS de l'application. */
public class StockView extends VBox {
    private final StockController controller = new StockController();
    private final TableView<Materiau> tableau = new TableView<>();
    private final javafx.collections.ObservableList<Materiau> materiaux = FXCollections.observableArrayList();
    private final FilteredList<Materiau> visibles = new FilteredList<>(materiaux, materiau -> true);
    private final TextField recherche = new TextField();
    private final ComboBox<String> filtreUnite = new ComboBox<>();
    private final ComboBox<String> filtreEtat = new ComboBox<>();
    private final Label nbResultats = new Label();
    private final ComboBox<Materiau> materiauMouvement = new ComboBox<>();
    private final ComboBox<String> type = new ComboBox<>();
    private final TextField quantite = new TextField("1");
    private final ComboBox<Choix> chantier = new ComboBox<>();
    private final TextField fournisseur = new TextField();
    private final Label utilisateur = new Label();
    private final TextArea historique = new TextArea();
    private final Label nbMateriaux = new Label("—");
    private final Label nbFaibles = new Label("—");
    private final Label nbDisponibles = new Label("—");
    private final PieChart repartition = new PieChart();
    private final BarChart<String, Number> valeurs = new BarChart<>(new CategoryAxis(), new NumberAxis());
    private final Label valeurTotale = new Label("0 DH");

    public StockView() {
        getStyleClass().addAll("stock-page", "dashboard-page");
        setFillWidth(true);
        VBox titres = new VBox(5, Ui.titre(I18n.get("stock.title")), Ui.sousTitre(I18n.get("stock.subtitle")));
        titres.getStyleClass().add("stock-heading");

        HBox indicateurs = new HBox(12,
                carte(I18n.get("stock.kpi.total"), nbMateriaux),
                carte(I18n.get("stock.kpi.normal"), nbDisponibles),
                carte(I18n.get("stock.kpi.low"), nbFaibles));
        indicateurs.getStyleClass().add("summary-row");
        indicateurs.getChildren().forEach(node -> HBox.setHgrow(node, Priority.ALWAYS));

        TableColumn<Materiau, String> etat = colonne(I18n.get("stock.col.status"),
                materiau -> materiau.sousSeuil() ? "Stock faible" : "Normal");
        etat.setCellFactory(column -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                badge.setText(I18n.translateStatus(value));
                badge.getStyleClass().setAll("status-pill",
                        "Normal".equals(value) ? "status-active" : "status-warning");
                setGraphic(badge);
                setText(null);
            }
        });
        tableau.getColumns().addAll(List.of(
                colonne(I18n.get("stock.col.id"), materiau -> Integer.toString(materiau.id())),
                colonne(I18n.get("stock.col.material"), Materiau::nom),
                colonne(I18n.get("stock.col.unit"), Materiau::unite),
                colonne(I18n.get("stock.col.stock"), materiau -> materiau.quantiteStock().toPlainString()),
                colonne(I18n.get("stock.col.threshold"), materiau -> materiau.seuilMinimum().toPlainString()),
                colonne(I18n.get("stock.col.price"), materiau -> materiau.prixUnitaire().toPlainString()), etat));
        tableau.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableau.getStyleClass().add("data-table");
        tableau.setPlaceholder(Ui.sousTitre(I18n.get("stock.empty")));
        tableau.setMinHeight(350);
        tableau.setPrefHeight(440);
        recherche.setPromptText(I18n.get("stock.search"));
        Ui.input(recherche);
        SortedList<Materiau> tries = new SortedList<>(visibles);
        tries.comparatorProperty().bind(tableau.comparatorProperty());
        tableau.setItems(tries);
        filtreEtat.getItems().addAll(I18n.get("stock.filter.all_status"),
                I18n.get("stock.filter.low_stock"), I18n.get("stock.filter.normal_stock"));
        filtreEtat.setValue(I18n.get("stock.filter.all_status"));
        filtreUnite.setValue(I18n.get("stock.filter.all_units"));
        filtreEtat.setPromptText(I18n.get("stock.filter.status"));
        filtreUnite.setPromptText(I18n.get("stock.filter.unit"));
        Ui.input(filtreEtat);
        Ui.input(filtreUnite);
        filtreEtat.setPrefWidth(175);
        filtreUnite.setPrefWidth(175);
        recherche.textProperty().addListener((observable, oldValue, newValue) -> appliquerFiltres());
        filtreEtat.valueProperty().addListener((observable, oldValue, newValue) -> appliquerFiltres());
        filtreUnite.valueProperty().addListener((observable, oldValue, newValue) -> appliquerFiltres());
        Button reinitialiser = new Button(I18n.get("common.clear"));
        Ui.button(reinitialiser, "btn-secondary");
        reinitialiser.setOnAction(event -> {
            recherche.clear();
            filtreEtat.setValue(I18n.get("stock.filter.all_status"));
            filtreUnite.setValue(I18n.get("stock.filter.all_units"));
            appliquerFiltres();
        });
        FlowPane filtres = new FlowPane(8, 8, filtreUnite, filtreEtat, reinitialiser, nbResultats);
        filtres.setAlignment(Pos.CENTER_LEFT);
        tableau.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
            if (selected != null) {
                materiauMouvement.setValue(selected);
                chargerHistorique(selected.id());
            }
        });
        TableContextMenuSupport.install(
                tableau,
                materiau -> Ui.info(I18n.format("stock.details", materiau.nom(), materiau.unite(),
                        materiau.quantiteStock(), materiau.seuilMinimum(), materiau.prixUnitaire(), I18n.currencyUnit())),
                this::formulaireMateriau,
                materiau -> {
                    if (Ui.confirmer(I18n.format("stock.msg.delete_confirm", materiau.nom()))) {
                        try {
                            controller.supprimer(materiau.id());
                            charger();
                            ToastNotification.show(tableau, I18n.get("stock.toast.deleted"));
                        } catch (Exception exception) {
                            Ui.erreur(exception);
                        }
                    }
                },
                () -> true,
                () -> UserSession.getInstance().isAdmin()
        );

        Button ajouter = new Button(I18n.get("stock.btn.add"));
        Ui.button(ajouter, "btn-primary");
        Button modifier = new Button(I18n.get("common.edit"));
        Ui.button(modifier, "btn-secondary");
        Button supprimer = new Button(I18n.get("common.delete"));
        Ui.button(supprimer, "btn-danger-ghost");
        boolean admin = UserSession.getInstance().isAdmin();
        supprimer.setVisible(admin);
        supprimer.setManaged(admin);
        Button actualiser = new Button(I18n.get("common.refresh"));
        Ui.button(actualiser, "btn-secondary");
        ajouter.setOnAction(event -> formulaireMateriau(null));
        modifier.setOnAction(event -> {
            Materiau selected = tableau.getSelectionModel().getSelectedItem();
            if (selected != null) formulaireMateriau(selected);
            else Ui.info(I18n.get("stock.msg.select"));
        });
        supprimer.setOnAction(event -> supprimerMateriau());
        actualiser.setOnAction(event -> charger());
        FlowPane actions = new FlowPane(8, 8, ajouter, modifier, supprimer, actualiser,
                ExportRapport.bouton(tableau, "stock"));
        actions.getStyleClass().add("stock-actions");
        VBox liste = new VBox(12, titreSection(I18n.get("stock.section.list")), recherche, filtres, tableau, actions);
        liste.getStyleClass().add("panel");
        liste.setMinWidth(560);
        VBox.setVgrow(tableau, Priority.ALWAYS);
        HBox.setHgrow(liste, Priority.ALWAYS);

        type.getItems().addAll("ENTREE", "SORTIE");
        I18n.configureStatusCombo(type);
        type.setValue("SORTIE");
        for (Control field : new Control[]{materiauMouvement, type, quantite, chantier, fournisseur}) Ui.input(field);
        materiauMouvement.setMaxWidth(Double.MAX_VALUE);
        type.setMaxWidth(Double.MAX_VALUE);
        quantite.setPromptText(I18n.get("stock.form.quantity_prompt"));
        chantier.setPromptText(I18n.get("stock.form.site_prompt"));
        chantier.setMaxWidth(Double.MAX_VALUE);
        try {
            chantier.setItems(FXCollections.observableArrayList(controller.chantiers()));
        } catch (Exception exception) {
            Ui.erreur(exception);
        }
        Utilisateur connectedUser = SessionManager.getUtilisateur();
        utilisateur.setText(connectedUser == null ? I18n.get("stock.user.disconnected") : connectedUser.getNom());
        fournisseur.setPromptText(I18n.get("stock.form.supplier_prompt"));
        Button enregistrer = new Button(I18n.get("stock.btn.save_movement"));
        Ui.button(enregistrer, "btn-primary");
        enregistrer.setMaxWidth(Double.MAX_VALUE);
        enregistrer.setOnAction(event -> mouvement());
        historique.setEditable(false);
        historique.setPrefRowCount(6);
        historique.getStyleClass().add("stock-history");
        VBox details = new VBox(9,
                titreSection(I18n.get("stock.section.movement")),
                Ui.labelChamp(I18n.get("stock.form.material")), materiauMouvement,
                Ui.labelChamp(I18n.get("stock.form.type")), type,
                Ui.labelChamp(I18n.get("stock.form.quantity")), quantite,
                Ui.labelChamp(I18n.get("stock.form.site")), chantier,
                Ui.labelChamp(I18n.get("stock.form.supplier")), fournisseur,
                Ui.labelChamp(I18n.get("stock.form.user")), utilisateur,
                enregistrer,
                titreSection(I18n.get("stock.section.history")), historique);
        details.getStyleClass().addAll("panel", "stock-form");
        details.setPrefWidth(330);
        details.setMinWidth(260);
        HBox contenu = new HBox(16, liste, details);
        contenu.setAlignment(Pos.TOP_LEFT);
        getChildren().addAll(titres, indicateurs, contenu, panneauStatistiques());
        charger();
    }

    private VBox carte(String label, Label valeur) {
        Label libelle = new Label(label);
        libelle.getStyleClass().add("summary-label");
        valeur.getStyleClass().add("summary-value");
        VBox card = new VBox(9, libelle, valeur);
        card.getStyleClass().add("summary-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private Label titreSection(String titre) {
        Label label = new Label(titre);
        label.getStyleClass().add("section-title");
        return label;
    }

    private TableColumn<Materiau, String> colonne(String titre, Function<Materiau, String> value) {
        TableColumn<Materiau, String> column = new TableColumn<>(titre);
        column.setCellValueFactory(row -> new SimpleStringProperty(value.apply(row.getValue())));
        return column;
    }

    private void charger() {
        try {
            List<Materiau> data = controller.lister();
            materiaux.setAll(data);
            String selectedUnit = filtreUnite.getValue();
            List<String> units = new ArrayList<>();
            units.add(I18n.get("stock.filter.all_units"));
            units.addAll(data.stream().map(Materiau::unite).distinct().sorted().toList());
            filtreUnite.setItems(FXCollections.observableArrayList(units));
            filtreUnite.setValue(units.contains(selectedUnit) ? selectedUnit : I18n.get("stock.filter.all_units"));
            appliquerFiltres();
            materiauMouvement.setItems(FXCollections.observableArrayList(data));
            if (!data.isEmpty()) materiauMouvement.setValue(data.get(0));
            else materiauMouvement.getSelectionModel().clearSelection();
            nbMateriaux.setText(Integer.toString(data.size()));
            nbFaibles.setText(Long.toString(data.stream().filter(Materiau::sousSeuil).count()));
            nbDisponibles.setText(Long.toString(data.stream().filter(materiau -> !materiau.sousSeuil()).count()));
            actualiserStatistiques(data);
        } catch (Exception exception) {
            Ui.erreur(exception);
        }
    }

    private VBox panneauStatistiques() {
        repartition.setTitle(I18n.get("stock.statistics.state"));
        repartition.setAnimated(false);
        repartition.setPrefHeight(300);
        valeurs.setTitle(I18n.get("stock.statistics.value_title"));
        valeurs.setAnimated(false);
        valeurs.setLegendVisible(false);
        valeurs.setPrefHeight(300);
        valeurs.getXAxis().setLabel(I18n.get("stock.statistics.material_axis"));
        valeurs.getYAxis().setLabel(I18n.currencyUnit());
        HBox graphiques = new HBox(12, repartition, valeurs);
        repartition.setMinWidth(0);
        valeurs.setMinWidth(0);
        repartition.setMaxWidth(Double.MAX_VALUE);
        valeurs.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(repartition, Priority.ALWAYS);
        HBox.setHgrow(valeurs, Priority.ALWAYS);
        VBox panneau = new VBox(12, titreSection(I18n.get("stock.statistics.title")),
                Ui.sousTitre(I18n.get("stock.statistics.subtitle")),
                carte(I18n.get("stock.statistics.total_value"), valeurTotale), graphiques);
        panneau.getStyleClass().addAll("panel", "stock-stats-root");
        var stylesheet = getClass().getResource("/css/stock-statistiques.css");
        if (stylesheet != null) panneau.getStylesheets().add(stylesheet.toExternalForm());
        return panneau;
    }

    private void actualiserStatistiques(List<Materiau> data) {
        long faible = StatistiquesStock.nombreFaibles(data);
        long normal = data.size() - faible;
        repartition.getData().clear();
        if (normal > 0) repartition.getData().add(new PieChart.Data(
                I18n.get("stock.statistics.normal") + " (" + normal + ")", normal));
        if (faible > 0) repartition.getData().add(new PieChart.Data(
                I18n.get("stock.statistics.low") + " (" + faible + ")", faible));
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        for (Materiau materiau : data) {
            serie.getData().add(new XYChart.Data<>(materiau.nom() + " (#" + materiau.id() + ")",
                    StatistiquesStock.valeur(materiau)));
        }
        valeurs.getData().setAll(List.of(serie));
        valeurTotale.setText(StatistiquesStock.valeurTotale(data)
                .setScale(2, java.math.RoundingMode.HALF_UP).toPlainString() + " " + I18n.currencyUnit());
    }

    private void appliquerFiltres() {
        String unit = I18n.get("stock.filter.all_units").equals(filtreUnite.getValue())
                ? "Toutes les unités" : filtreUnite.getValue();
        String status = I18n.get("stock.filter.low_stock").equals(filtreEtat.getValue())
                ? "Stock faible"
                : I18n.get("stock.filter.normal_stock").equals(filtreEtat.getValue())
                ? "Stock normal" : "Tous les stocks";
        visibles.setPredicate(FiltresStock.materiaux(recherche.getText(), unit, status));
        int count = visibles.size();
        nbResultats.setText(I18n.format(count == 1 ? "common.count.one" : "common.count.many", count));
    }

    private void formulaireMateriau(Materiau existing) {
        String[] valeurs = Ui.formulaire(
                existing == null ? I18n.get("stock.dialog.add") : I18n.get("stock.dialog.edit"),
                new String[]{I18n.get("stock.field.name"), I18n.get("stock.field.unit"),
                        I18n.get("stock.field.threshold"), I18n.get("stock.field.unit_price")},
                existing == null ? new String[]{"", "sac", "10", "0"}
                        : new String[]{existing.nom(), existing.unite(), existing.seuilMinimum().toPlainString(),
                                existing.prixUnitaire().toPlainString()});
        if (valeurs == null) return;
        try {
            if (existing == null) controller.ajouter(valeurs[0], valeurs[1], valeurs[2], valeurs[3]);
            else controller.modifier(existing.id(), valeurs[0], valeurs[1], valeurs[2], valeurs[3]);
            charger();
            ToastNotification.show(tableau, I18n.get(existing == null
                    ? "stock.toast.added" : "stock.toast.updated"));
        } catch (Exception exception) {
            Ui.erreur(exception);
        }
    }

    private void supprimerMateriau() {
        Materiau materiau = tableau.getSelectionModel().getSelectedItem();
        if (materiau == null) {
            Ui.info(I18n.get("stock.msg.select_delete"));
            return;
        }
        if (!Ui.confirmer(I18n.format("stock.msg.delete_confirm", materiau.nom()))) return;
        try {
            controller.supprimer(materiau.id());
            charger();
            ToastNotification.show(tableau, I18n.get("stock.toast.deleted"));
        } catch (Exception exception) {
            Ui.erreur(exception);
        }
    }

    private void mouvement() {
        Materiau materiau = materiauMouvement.getValue();
        if (materiau == null) {
            Ui.info(I18n.get("stock.msg.select"));
            return;
        }
        try {
            Utilisateur connectedUser = SessionManager.getUtilisateur();
            if (connectedUser == null) throw new IllegalStateException(I18n.get("stock.msg.login_required"));
            Choix selectedSite = chantier.getValue();
            Materiau updated = controller.mouvement(materiau.id(), type.getValue(), quantite.getText(),
                    selectedSite == null ? "" : Integer.toString(selectedSite.id()),
                    fournisseur.getText(), Integer.toString(connectedUser.getIdUser()));
            charger();
            chargerHistorique(materiau.id());
            quantite.setText("1");
            fournisseur.clear();
            if (updated.sousSeuil()) {
                Ui.info(I18n.format("stock.msg.movement_low", updated.quantiteStock(), updated.unite()));
            } else {
                Ui.info(I18n.format("stock.msg.movement_ok", updated.quantiteStock(), updated.unite()));
            }
        } catch (Exception exception) {
            Ui.erreur(exception);
        }
    }

    private void chargerHistorique(int id) {
        try {
            StringBuilder history = new StringBuilder();
            for (MouvementStock mouvement : controller.historique(id)) {
                history.append(mouvement.date()).append(" · ")
                        .append(I18n.translateStatus(mouvement.type().name()))
                        .append(" · ").append(mouvement.quantite()).append("\n");
            }
            historique.setText(history.toString());
        } catch (Exception exception) {
            historique.setText(I18n.format("stock.history.error", exception.getMessage()));
        }
    }
}
