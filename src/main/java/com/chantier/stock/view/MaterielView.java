package com.chantier.stock.view;

import com.chantier.stock.controller.MaterielController;
import com.chantier.stock.model.Materiel;
import com.chantier.stock.service.FiltresStock;
import com.chantier.util.I18n;
import com.chantier.util.UserSession;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

public class MaterielView extends VBox {
    private final MaterielController controller = new MaterielController();
    private final TableView<Materiel> tableau = new TableView<>();
    private final javafx.collections.ObservableList<Materiel> materiels = FXCollections.observableArrayList();
    private final FilteredList<Materiel> visibles = new FilteredList<>(materiels, materiel -> true);
    private final TextField recherche = new TextField();
    private final ComboBox<String> filtreDisponibilite = new ComboBox<>();
    private final Label resultats = new Label();
    private final Label total = new Label("—");
    private final Label disponible = new Label("—");
    private final Label affecte = new Label("—");

    public MaterielView() {
        getStyleClass().addAll("stock-page", "dashboard-page");
        VBox titres = new VBox(5, Ui.titre(I18n.get("materiel.title")),
                Ui.sousTitre(I18n.get("materiel.subtitle")));
        HBox indicateurs = new HBox(12,
                carte(I18n.get("materiel.kpi.total"), total),
                carte(I18n.get("materiel.kpi.available"), disponible),
                carte(I18n.get("materiel.kpi.unavailable"), affecte));
        indicateurs.getStyleClass().add("summary-row");
        indicateurs.getChildren().forEach(node -> HBox.setHgrow(node, Priority.ALWAYS));

        TableColumn<Materiel, String> etat = col(I18n.get("materiel.col.available"),
                materiel -> materiel.disponible() ? "Oui" : "Non");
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
                        "Oui".equals(value) ? "status-active" : "status-inactive");
                setGraphic(badge);
                setText(null);
            }
        });
        tableau.getColumns().addAll(List.of(
                col(I18n.get("materiel.col.id"), materiel -> Integer.toString(materiel.id())),
                col(I18n.get("materiel.col.name"), Materiel::nom),
                col(I18n.get("materiel.col.ref"), Materiel::reference),
                col(I18n.get("materiel.col.state"), Materiel::etat),
                etat));
        tableau.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableau.getStyleClass().add("data-table");
        tableau.setMinHeight(390);
        tableau.setPlaceholder(new Label(I18n.get("common.table.empty")));
        SortedList<Materiel> tries = new SortedList<>(visibles);
        tries.comparatorProperty().bind(tableau.comparatorProperty());
        tableau.setItems(tries);

        recherche.setPromptText(I18n.get("materiel.search"));
        Ui.input(recherche);
        filtreDisponibilite.getItems().addAll(I18n.get("materiel.filter.all"),
                I18n.get("materiel.filter.available"), I18n.get("materiel.filter.unavailable"));
        filtreDisponibilite.setValue(I18n.get("materiel.filter.all"));
        Ui.input(filtreDisponibilite);
        recherche.textProperty().addListener((observable, oldValue, newValue) -> appliquerFiltres());
        filtreDisponibilite.valueProperty().addListener((observable, oldValue, newValue) -> appliquerFiltres());
        Button reset = new Button(I18n.get("common.clear"));
        Ui.button(reset, "btn-secondary");
        reset.setOnAction(event -> {
            recherche.clear();
            filtreDisponibilite.setValue(I18n.get("materiel.filter.all"));
            appliquerFiltres();
        });
        FlowPane filtres = new FlowPane(8, 8, filtreDisponibilite, reset, resultats);

        TableContextMenuSupport.install(
                tableau,
                materiel -> Ui.info(I18n.format("materiel.details",
                        materiel.nom(), materiel.reference(), materiel.etat(),
                        I18n.translateStatus(materiel.disponible() ? "Oui" : "Non"))),
                this::formulaire,
                materiel -> {
                    if (Ui.confirmer(I18n.format("materiel.msg.delete_confirm", materiel.nom()))) {
                        try {
                            controller.supprimer(materiel.id());
                            charger();
                            ToastNotification.show(tableau, I18n.get("materiel.toast.deleted"));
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
        Button attribuer = new Button(I18n.get("materiel.btn.assign"));
        Ui.button(attribuer, "btn-secondary");
        Button liberer = new Button(I18n.get("materiel.btn.release"));
        Ui.button(liberer, "btn-secondary");
        Button actualiser = new Button(I18n.get("common.refresh"));
        Ui.button(actualiser, "btn-secondary");
        ajouter.setOnAction(event -> formulaire(null));
        modifier.setOnAction(event -> {
            Materiel selected = selection();
            if (selected != null) formulaire(selected);
        });
        supprimer.setOnAction(event -> {
            Materiel selected = selection();
            if (selected == null || !Ui.confirmer(I18n.format("materiel.msg.delete_confirm", selected.nom()))) return;
            try {
                controller.supprimer(selected.id());
                charger();
                ToastNotification.show(tableau, I18n.get("materiel.toast.deleted"));
            } catch (Exception exception) {
                Ui.erreur(exception);
            }
        });
        attribuer.setOnAction(event -> {
            Materiel selected = selection();
            if (selected == null) return;
            try {
                Integer id = Ui.demanderEntier(I18n.get("materiel.assign.title"), I18n.get("materiel.assign.prompt"));
                if (id != null) {
                    controller.affecter(selected.id(), id);
                    charger();
                    Ui.info(I18n.get("materiel.msg.assigned"));
                }
            } catch (Exception exception) {
                Ui.erreur(exception);
            }
        });
        liberer.setOnAction(event -> {
            Materiel selected = selection();
            if (selected == null) return;
            try {
                controller.liberer(selected.id());
                charger();
                Ui.info(I18n.get("materiel.msg.released"));
            } catch (Exception exception) {
                Ui.erreur(exception);
            }
        });
        actualiser.setOnAction(event -> charger());
        FlowPane boutons = new FlowPane(8, 8, ajouter, modifier, supprimer, attribuer, liberer,
                actualiser, ExportRapport.bouton(tableau, "materiel"));
        boutons.getStyleClass().add("stock-actions");
        VBox tableauPanel = new VBox(15, Ui.labelChamp(I18n.get("materiel.section.inventory")),
                recherche, filtres, tableau, boutons);
        tableauPanel.getStyleClass().add("panel");
        getChildren().addAll(titres, indicateurs, tableauPanel);
        charger();
    }

    private void appliquerFiltres() {
        String disponibilite = I18n.get("materiel.filter.available").equals(filtreDisponibilite.getValue())
                ? "Disponibles"
                : I18n.get("materiel.filter.unavailable").equals(filtreDisponibilite.getValue())
                ? "Indisponibles" : "Tous les matériels";
        visibles.setPredicate(FiltresStock.materiels(recherche.getText(), disponibilite));
        int count = visibles.size();
        resultats.setText(I18n.format(count == 1 ? "common.count.one" : "common.count.many", count));
    }

    private VBox carte(String label, Label valeur) {
        Label l = new Label(label);
        l.getStyleClass().add("summary-label");
        valeur.getStyleClass().add("summary-value");
        VBox card = new VBox(9, l, valeur);
        card.getStyleClass().add("summary-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private TableColumn<Materiel, String> col(String titre, Function<Materiel, String> fn) {
        TableColumn<Materiel, String> column = new TableColumn<>(titre);
        column.setCellValueFactory(row -> new SimpleStringProperty(fn.apply(row.getValue())));
        return column;
    }

    private Materiel selection() {
        Materiel materiel = tableau.getSelectionModel().getSelectedItem();
        if (materiel == null) Ui.info(I18n.get("materiel.msg.select"));
        return materiel;
    }

    private void charger() {
        try {
            List<Materiel> data = controller.lister();
            materiels.setAll(data);
            appliquerFiltres();
            total.setText(Integer.toString(data.size()));
            disponible.setText(Long.toString(data.stream().filter(Materiel::disponible).count()));
            affecte.setText(Long.toString(data.stream().filter(materiel -> !materiel.disponible()).count()));
        } catch (Exception exception) {
            Ui.erreur(exception);
        }
    }

    private void formulaire(Materiel materiel) {
        String[] valeurs = Ui.formulaire(
                materiel == null ? I18n.get("materiel.dialog.add") : I18n.get("materiel.dialog.edit"),
                new String[]{I18n.get("materiel.field.name"), I18n.get("materiel.field.ref"),
                        I18n.get("materiel.field.state")},
                materiel == null
                        ? new String[]{"", "", I18n.get("materiel.field.good_state")}
                        : new String[]{materiel.nom(), materiel.reference(), materiel.etat()});
        if (valeurs == null) return;
        try {
            if (materiel == null) controller.ajouter(valeurs[0], valeurs[1], valeurs[2]);
            else controller.modifier(materiel.id(), valeurs[0], valeurs[1], valeurs[2]);
            charger();
            ToastNotification.show(tableau, I18n.get(materiel == null
                    ? "materiel.toast.added" : "materiel.toast.updated"));
        } catch (Exception exception) {
            Ui.erreur(exception);
        }
    }
}
