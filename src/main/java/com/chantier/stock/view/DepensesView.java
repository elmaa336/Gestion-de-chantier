package com.chantier.stock.view;

import com.chantier.model.Utilisateur;
import com.chantier.stock.controller.DepenseController;
import com.chantier.stock.model.Budget;
import com.chantier.stock.model.Choix;
import com.chantier.stock.model.Depense;
import com.chantier.util.AppPreferences;
import com.chantier.util.I18n;
import com.chantier.util.SessionManager;
import com.chantier.util.UserSession;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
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
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

public class DepensesView extends VBox {
    private final DepenseController controller = new DepenseController();
    private final TableView<Depense> tableau = new TableView<>();
    private final javafx.collections.ObservableList<Depense> depenses = FXCollections.observableArrayList();
    private final TextField recherche = new TextField();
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
        indicateurs.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));
        etatBudget.getStyleClass().addAll("status-pill", "status-inactive");

        tableau.getColumns().addAll(List.of(
                col(I18n.get("budget.col.id"), d -> "" + d.id()),
                col(I18n.get("budget.col.date"), d -> d.date().toString()),
                col(I18n.get("budget.col.category"), d -> "" + d.idCategorie()),
                col(I18n.get("budget.col.label"), Depense::libelle),
                col(I18n.format("budget.col.amount", I18n.currencyUnit()), d -> d.montant().toPlainString())));
        tableau.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableau.getStyleClass().add("data-table");
        tableau.setMinHeight(400);
        recherche.setPromptText(I18n.get("budget.search"));
        Ui.input(recherche);
        TableContextMenuSupport.installSearch(tableau, recherche, depenses,
                d -> d.libelle() + " " + d.idCategorie() + " " + d.date() + " " + d.montant());
        TableContextMenuSupport.install(
                tableau,
                depense -> Ui.info(I18n.format("budget.details",
                        depense.libelle(), depense.montant(), I18n.currencyUnit(),
                        depense.date(), depense.idCategorie(),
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
        ajouter.setOnAction(e -> formulaire(null));
        modifier.setOnAction(e -> {
            var d = tableau.getSelectionModel().getSelectedItem();
            if (d == null) Ui.info(I18n.get("budget.msg.select_expense"));
            else formulaire(d);
        });
        supprimer.setOnAction(e -> {
            var d = tableau.getSelectionModel().getSelectedItem();
            if (d == null) {
                Ui.info(I18n.get("budget.msg.select_expense"));
                return;
            }
            if (!Ui.confirmer(I18n.format("budget.msg.delete_confirm", d.libelle()))) return;
            try {
                controller.supprimer(d.id());
                charger();
                ToastNotification.show(tableau, I18n.get("budget.toast.deleted"));
            } catch (Exception ex) {
                Ui.erreur(ex);
            }
        });
        actualiser.setOnAction(e -> charger());
        HBox commandes = new HBox(8, ajouter, modifier, supprimer, actualiser);
        commandes.getStyleClass().add("stock-actions");
        VBox panneau = new VBox(14, Ui.labelChamp(I18n.get("budget.section.list")), recherche, tableau, commandes);
        panneau.getStyleClass().add("panel");
        VBox section = new VBox(14, panneau, etatBudget);
        chantiers.setOnAction(e -> charger());
        getChildren().addAll(titres, choix, indicateurs, section);
        try {
            chantiers.setItems(FXCollections.observableArrayList(controller.chantiers()));
            if (!chantiers.getItems().isEmpty()) chantiers.getSelectionModel().select(0);
        } catch (Exception ex) {
            Ui.erreur(ex);
        }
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
        TableColumn<Depense, String> c = new TableColumn<>(titre);
        c.setCellValueFactory(r -> new SimpleStringProperty(fn.apply(r.getValue())));
        return c;
    }

    private void charger() {
        Choix ch = chantiers.getValue();
        if (ch == null) return;
        try {
            depenses.setAll(controller.lister(ch.id()));
            Budget b = controller.budget(ch.id());
            String curr = I18n.currencyUnit();
            prevu.setText(b.prevu() + " " + curr);
            consomme.setText(b.depenses() + " " + curr);
            restant.setText(b.restant() + " " + curr);
            etatBudget.setText(I18n.get(b.depasse() ? "budget.status.over" : "budget.status.ok"));
            etatBudget.getStyleClass().setAll("status-pill", b.depasse() ? "status-danger" : "status-active");
        } catch (Exception ex) {
            Ui.erreur(ex);
        }
    }

    private void formulaire(Depense d) {
        Choix ch = chantiers.getValue();
        if (ch == null) {
            Ui.info(I18n.get("budget.msg.select_site"));
            return;
        }
        try {
            var categories = controller.categories();
            if (categories.isEmpty()) {
                Ui.info(I18n.get("budget.msg.no_category"));
                return;
            }
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle(I18n.get(d == null ? "budget.dialog.add" : "budget.dialog.edit"));
            ButtonType okType = new ButtonType(I18n.get("common.save"), ButtonBar.ButtonData.OK_DONE);
            ButtonType cancelType = new ButtonType(I18n.get("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
            dialog.getDialogPane().getButtonTypes().addAll(okType, cancelType);
            ComboBox<Choix> categorie = new ComboBox<>(FXCollections.observableArrayList(categories));
            categorie.setValue(categories.stream().filter(c -> d != null && c.id() == d.idCategorie()).findFirst().orElse(categories.get(0)));
            TextField libelle = new TextField(d == null ? "" : d.libelle());
            TextField montant = new TextField(d == null ? "" : d.montant().toPlainString());
            DatePicker date = new DatePicker(d == null ? LocalDate.now() : d.date());
            Ui.input(categorie);
            Ui.input(libelle);
            Ui.input(montant);
            Ui.input(date);
            GridPane grille = new GridPane();
            grille.setHgap(12);
            grille.setVgap(12);
            grille.setPadding(new Insets(16));
            grille.addRow(0, Ui.labelChamp(I18n.get("budget.form.site")), new Label(ch.libelle()));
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
            Utilisateur connecte = SessionManager.getUtilisateur();
            if (connecte == null) throw new IllegalStateException(I18n.get("stock.msg.login_required"));
            Depense valeur = controller.creer(d == null ? 0 : d.id(), ch.id(), categorie.getValue().id(),
                    d == null ? connecte.getIdUser() : d.idUser(), libelle.getText(), montant.getText(), date.getValue());
            if (d == null) controller.ajouter(valeur);
            else controller.modifier(valeur);
            charger();
            ToastNotification.show(tableau, I18n.get(d == null ? "budget.toast.added" : "budget.toast.updated"));
        } catch (Exception ex) {
            Ui.erreur(ex);
        }
    }
}
