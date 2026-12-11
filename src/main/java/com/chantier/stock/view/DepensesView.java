package com.chantier.stock.view;

import com.chantier.model.Utilisateur;
import com.chantier.stock.controller.DepenseController;
import com.chantier.stock.model.Budget;
import com.chantier.stock.model.Choix;
import com.chantier.stock.model.Depense;
import com.chantier.stock.service.FiltresStock;
import com.chantier.util.AppPreferences;
import com.chantier.util.I18n;
import com.chantier.util.SessionManager;
import com.chantier.util.UserSession;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class DepensesView extends VBox {
    private final DepenseController controller = new DepenseController();
    private final TableView<Depense> tableau = new TableView<>();
    private final javafx.collections.ObservableList<Depense> depenses = FXCollections.observableArrayList();
    private final FilteredList<Depense> depensesFiltrees = new FilteredList<>(depenses, depense -> true);
    private final TextField recherche = new TextField();
    private final ComboBox<Choix> filtreCategorie = new ComboBox<>();
    private final DatePicker dateDebut = new DatePicker();
    private final DatePicker dateFin = new DatePicker();
    private final Label nombreResultats = new Label();
    private final Label messageDates = new Label();
    private final Map<Integer, String> categoriesParId = new HashMap<>();
    private final GraphiquesBudgetView graphiquesBudget = new GraphiquesBudgetView();
    private final ComboBox<Choix> chantiers = new ComboBox<>();
    private final Label prevu = new Label("—");
    private final Label consomme = new Label("—");
    private final Label restant = new Label("—");
    private final Label etatBudget = new Label(I18n.get("budget.status.select"));

    public DepensesView() {
        getStyleClass().addAll("stock-page", "dashboard-page");
        VBox titres = new VBox(5, Ui.titre(I18n.get("budget.title")),
                Ui.sousTitre(I18n.get("budget.subtitle")));
        Ui.input(chantiers);
        chantiers.setPrefWidth(330);
        HBox choix = new HBox(12, Ui.labelChamp(I18n.get("budget.site_label")), chantiers);
        choix.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        HBox indicateurs = new HBox(12,
                carte(I18n.get("budget.kpi.planned"), prevu),
                carte(I18n.get("budget.kpi.spent"), consomme),
                carte(I18n.get("budget.kpi.remaining"), restant));
        indicateurs.getStyleClass().add("summary-row");
        indicateurs.getChildren().forEach(node -> HBox.setHgrow(node, Priority.ALWAYS));
        etatBudget.getStyleClass().addAll("status-pill", "status-inactive");

        tableau.getColumns().addAll(List.of(
                col(I18n.get("budget.col.id"), depense -> Integer.toString(depense.id())),
                col(I18n.get("budget.col.date"), depense -> depense.date().toString()),
                col(I18n.get("budget.col.category"), depense -> categoriesParId.getOrDefault(
                        depense.idCategorie(), Integer.toString(depense.idCategorie()))),
                col(I18n.get("budget.col.label"), Depense::libelle),
                col(I18n.format("budget.col.amount", I18n.currencyUnit()),
                        depense -> depense.montant().toPlainString())));
        tableau.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableau.getStyleClass().add("data-table");
        tableau.setMinHeight(400);
        tableau.setPlaceholder(new Label(I18n.get("common.table.empty")));
        SortedList<Depense> depensesTriees = new SortedList<>(depensesFiltrees);
        depensesTriees.comparatorProperty().bind(tableau.comparatorProperty());
        tableau.setItems(depensesTriees);

        recherche.setPromptText(I18n.get("budget.search"));
        Ui.input(recherche);
        Ui.input(filtreCategorie);
        Ui.input(dateDebut);
        Ui.input(dateFin);
        filtreCategorie.setPrefWidth(210);
        dateDebut.setPrefWidth(160);
        dateFin.setPrefWidth(160);
        filtreCategorie.setPromptText(I18n.get("budget.filter.all_categories"));
        dateDebut.setPromptText(I18n.get("common.from"));
        dateFin.setPromptText(I18n.get("common.to"));
        messageDates.getStyleClass().add("status-danger");
        messageDates.setVisible(false);
        messageDates.setManaged(false);
        recherche.textProperty().addListener((observable, oldValue, newValue) -> appliquerFiltres());
        filtreCategorie.valueProperty().addListener((observable, oldValue, newValue) -> appliquerFiltres());
        dateDebut.valueProperty().addListener((observable, oldValue, newValue) -> appliquerFiltres());
        dateFin.valueProperty().addListener((observable, oldValue, newValue) -> appliquerFiltres());
        depensesFiltrees.addListener((javafx.collections.ListChangeListener<Depense>) change -> majNombreResultats());
        Button effacerFiltres = new Button(I18n.get("common.clear"));
        Ui.button(effacerFiltres, "btn-secondary");
        effacerFiltres.setOnAction(event -> {
            recherche.clear();
            filtreCategorie.getSelectionModel().selectFirst();
            dateDebut.setValue(null);
            dateFin.setValue(null);
            appliquerFiltres();
        });
        HBox controlesFiltres = new HBox(10, filtreCategorie,
                Ui.labelChamp(I18n.get("common.from")), dateDebut,
                Ui.labelChamp(I18n.get("common.to")), dateFin, effacerFiltres);
        controlesFiltres.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        controlesFiltres.setFillHeight(true);

        TableContextMenuSupport.install(
                tableau,
                depense -> Ui.info(I18n.format("budget.details",
                        depense.libelle(), depense.montant(), I18n.currencyUnit(),
                        depense.date(), categoriesParId.getOrDefault(depense.idCategorie(),
                                Integer.toString(depense.idCategorie())),
                        depense.refFacture() == null || depense.refFacture().isBlank()
                                ? "—" : depense.refFacture())),
                this::formulaire,
                depense -> {
                    if (Ui.confirmer(I18n.format("budget.msg.delete_confirm", depense.libelle()))) {
                        try {
                            controller.supprimer(depense.id());
                            charger();
                            ToastNotification.show(tableau, I18n.get("budget.toast.deleted"));
                        } catch (Exception exception) {
                            Ui.erreur(exception);
                        }
                    }
                },
                () -> true,
                () -> UserSession.getInstance().isAdmin()
        );

        Button ajouter = new Button(I18n.get("budget.btn.add"));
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
        ajouter.setOnAction(event -> formulaire(null));
        modifier.setOnAction(event -> {
            Depense selected = tableau.getSelectionModel().getSelectedItem();
            if (selected == null) Ui.info(I18n.get("budget.msg.select_expense"));
            else formulaire(selected);
        });
        supprimer.setOnAction(event -> {
            Depense selected = tableau.getSelectionModel().getSelectedItem();
            if (selected == null) {
                Ui.info(I18n.get("budget.msg.select_expense"));
                return;
            }
            if (!Ui.confirmer(I18n.format("budget.msg.delete_confirm", selected.libelle()))) return;
            try {
                controller.supprimer(selected.id());
                charger();
                ToastNotification.show(tableau, I18n.get("budget.toast.deleted"));
            } catch (Exception exception) {
                Ui.erreur(exception);
            }
        });
        actualiser.setOnAction(event -> charger());
        FlowPane commandes = new FlowPane(8, 8, ajouter, modifier, supprimer, actualiser,
                ExportRapport.bouton(tableau, "depenses"));
        commandes.getStyleClass().add("stock-actions");
        VBox panneau = new VBox(14, Ui.labelChamp(I18n.get("budget.section.list")), recherche,
                controlesFiltres, messageDates, nombreResultats, tableau, commandes);
        panneau.getStyleClass().add("panel");
        VBox section = new VBox(14, panneau, etatBudget);
        chantiers.valueProperty().addListener((observable, oldValue, newValue) -> charger());
        VBox zoneGraphiques = new VBox(12,
                Ui.labelChamp(I18n.get("budget.chart.title")), graphiquesBudget);
        zoneGraphiques.getStyleClass().add("panel");
        getChildren().addAll(titres, choix, indicateurs, section, zoneGraphiques);

        try {
            List<Choix> categories = controller.categories();
            categoriesParId.clear();
            for (Choix categorie : categories) categoriesParId.put(categorie.id(), categorie.libelle());
            var choixCategories = FXCollections.<Choix>observableArrayList();
            choixCategories.add(new Choix(0, I18n.get("budget.filter.all_categories")));
            choixCategories.addAll(categories);
            filtreCategorie.setItems(choixCategories);
            filtreCategorie.getSelectionModel().selectFirst();
            chantiers.setItems(FXCollections.observableArrayList(controller.chantiers()));
            if (!chantiers.getItems().isEmpty()) chantiers.getSelectionModel().selectFirst();
            tableau.refresh();
        } catch (Exception exception) {
            Ui.erreur(exception);
        }
        appliquerFiltres();
        charger();
    }

    private VBox carte(String texte, Label valeur) {
        Label label = new Label(texte);
        label.getStyleClass().add("summary-label");
        valeur.getStyleClass().add("summary-value");
        VBox card = new VBox(9, label, valeur);
        card.getStyleClass().add("summary-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private TableColumn<Depense, String> col(String titre, Function<Depense, String> fn) {
        TableColumn<Depense, String> column = new TableColumn<>(titre);
        column.setCellValueFactory(row -> new SimpleStringProperty(fn.apply(row.getValue())));
        return column;
    }

    private void charger() {
        Choix chantier = chantiers.getValue();
        if (chantier == null) {
            depenses.clear();
            prevu.setText("—");
            consomme.setText("—");
            restant.setText("—");
            etatBudget.setText(I18n.get("budget.status.select"));
            etatBudget.getStyleClass().setAll("status-pill", "status-inactive");
            graphiquesBudget.actualiser(List.of(), new Budget(java.math.BigDecimal.ZERO,
                    java.math.BigDecimal.ZERO), categoriesParId);
            appliquerFiltres();
            return;
        }
        try {
            List<Depense> toutes = controller.lister(chantier.id());
            Budget budget = controller.budget(chantier.id());
            depenses.setAll(toutes);
            prevu.setText(budget.prevu() + " " + I18n.currencyUnit());
            consomme.setText(budget.depenses() + " " + I18n.currencyUnit());
            restant.setText(budget.restant() + " " + I18n.currencyUnit());
            etatBudget.setText(I18n.get(budget.depasse() ? "budget.status.over" : "budget.status.ok"));
            etatBudget.getStyleClass().setAll("status-pill", budget.depasse() ? "status-danger" : "status-active");
            graphiquesBudget.actualiser(toutes, budget, categoriesParId);
            appliquerFiltres();
            tableau.refresh();
        } catch (Exception exception) {
            Ui.erreur(exception);
        }
    }

    private void appliquerFiltres() {
        Choix categorie = filtreCategorie.getValue();
        Integer idCategorie = categorie == null || categorie.id() == 0 ? null : categorie.id();
        boolean datesInversees = dateDebut.getValue() != null && dateFin.getValue() != null
                && dateDebut.getValue().isAfter(dateFin.getValue());
        messageDates.setText(datesInversees ? I18n.get("budget.filter.invalid_dates") : "");
        messageDates.setVisible(datesInversees);
        messageDates.setManaged(datesInversees);
        depensesFiltrees.setPredicate(FiltresStock.depenses(recherche.getText(), idCategorie,
                dateDebut.getValue(), dateFin.getValue()));
        majNombreResultats();
    }

    private void majNombreResultats() {
        int count = depensesFiltrees.size();
        nombreResultats.setText(I18n.format(count == 1 ? "budget.count.one" : "budget.count.many", count));
    }

    private void formulaire(Depense depense) {
        Choix chantier = chantiers.getValue();
        if (chantier == null) {
            Ui.info(I18n.get("budget.msg.select_site"));
            return;
        }
        try {
            List<Choix> categories = controller.categories();
            if (categories.isEmpty()) {
                Ui.info(I18n.get("budget.msg.no_category"));
                return;
            }
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle(I18n.get(depense == null ? "budget.dialog.add" : "budget.dialog.edit"));
            ButtonType okType = new ButtonType(I18n.get("common.save"), ButtonBar.ButtonData.OK_DONE);
            ButtonType cancelType = new ButtonType(I18n.get("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
            dialog.getDialogPane().getButtonTypes().addAll(okType, cancelType);
            ComboBox<Choix> categorie = new ComboBox<>(FXCollections.observableArrayList(categories));
            categorie.setValue(categories.stream()
                    .filter(option -> depense != null && option.id() == depense.idCategorie())
                    .findFirst().orElse(categories.get(0)));
            TextField libelle = new TextField(depense == null ? "" : depense.libelle());
            TextField montant = new TextField(depense == null ? "" : depense.montant().toPlainString());
            DatePicker date = new DatePicker(depense == null ? LocalDate.now() : depense.date());
            Ui.input(categorie);
            Ui.input(libelle);
            Ui.input(montant);
            Ui.input(date);
            GridPane grille = new GridPane();
            grille.setHgap(12);
            grille.setVgap(12);
            grille.setPadding(new Insets(16));
            grille.addRow(0, Ui.labelChamp(I18n.get("budget.form.site")), new Label(chantier.libelle()));
            grille.addRow(1, Ui.labelChamp(I18n.get("budget.form.category")), categorie);
            grille.addRow(2, Ui.labelChamp(I18n.get("budget.form.label")), libelle);
            grille.addRow(3, Ui.labelChamp(I18n.format("budget.form.amount", I18n.currencyUnit())), montant);
            grille.addRow(4, Ui.labelChamp(I18n.get("budget.form.date")), date);
            dialog.getDialogPane().setContent(grille);
            AppPreferences.applyTo(dialog);
            dialog.getDialogPane().getStyleClass().add("panel");
            ((Button) dialog.getDialogPane().lookupButton(okType)).getStyleClass().add("btn-primary");
            ((Button) dialog.getDialogPane().lookupButton(cancelType)).getStyleClass().add("btn-secondary");
            if (dialog.showAndWait().orElse(cancelType) != okType) return;
            Utilisateur connectedUser = SessionManager.getUtilisateur();
            if (connectedUser == null) throw new IllegalStateException(I18n.get("stock.msg.login_required"));
            Depense value = controller.creer(depense == null ? 0 : depense.id(), chantier.id(),
                    categorie.getValue().id(), depense == null ? connectedUser.getIdUser() : depense.idUser(),
                    libelle.getText(), montant.getText(), date.getValue());
            if (depense == null) controller.ajouter(value);
            else controller.modifier(value);
            charger();
            ToastNotification.show(tableau,
                    I18n.get(depense == null ? "budget.toast.added" : "budget.toast.updated"));
        } catch (Exception exception) {
            Ui.erreur(exception);
        }
    }
}
