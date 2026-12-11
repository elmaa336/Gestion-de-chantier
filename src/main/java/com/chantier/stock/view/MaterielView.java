package com.chantier.stock.view;

import com.chantier.stock.controller.MaterielController;
import com.chantier.stock.model.Materiel;
import com.chantier.util.I18n;
import com.chantier.util.UserSession;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

public class MaterielView extends VBox {
    private final MaterielController controller = new MaterielController();
    private final TableView<Materiel> tableau = new TableView<>();
    private final javafx.collections.ObservableList<Materiel> materiels = FXCollections.observableArrayList();
    private final TextField recherche = new TextField();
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
        indicateurs.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));

        TableColumn<Materiel, String> etat = col(I18n.get("materiel.col.available"),
                m -> m.disponible() ? "Oui" : "Non");
        etat.setCellFactory(c -> new TableCell<>() {
            final Label badge = new Label();

            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setGraphic(null);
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
                col(I18n.get("materiel.col.id"), m -> "" + m.id()),
                col(I18n.get("materiel.col.name"), Materiel::nom),
                col(I18n.get("materiel.col.ref"), Materiel::reference),
                col(I18n.get("materiel.col.state"), Materiel::etat),
                etat));
        tableau.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableau.getStyleClass().add("data-table");
        tableau.setMinHeight(390);
        recherche.setPromptText(I18n.get("materiel.search"));
        Ui.input(recherche);
        TableContextMenuSupport.installSearch(tableau, recherche, materiels,
                m -> m.nom() + " " + m.reference() + " " + m.etat() + " " + (m.disponible() ? "disponible" : "indisponible"));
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
        ajouter.setOnAction(e -> formulaire(null));
        modifier.setOnAction(e -> {
            var m = selection();
            if (m != null) formulaire(m);
        });
        supprimer.setOnAction(e -> {
            var m = selection();
            if (m != null && Ui.confirmer(I18n.format("materiel.msg.delete_confirm", m.nom()))) {
                try {
                    controller.supprimer(m.id());
                    charger();
                    ToastNotification.show(tableau, I18n.get("materiel.toast.deleted"));
                } catch (Exception ex) {
                    Ui.erreur(ex);
                }
            }
        });
        attribuer.setOnAction(e -> {
            var m = selection();
            if (m != null) {
                try {
                    Integer id = Ui.demanderEntier(
                            I18n.get("materiel.assign.title"),
                            I18n.get("materiel.assign.prompt"));
                    if (id != null) {
                        controller.affecter(m.id(), id);
                        charger();
                        Ui.info(I18n.get("materiel.msg.assigned"));
                    }
                } catch (Exception ex) {
                    Ui.erreur(ex);
                }
            }
        });
        liberer.setOnAction(e -> {
            var m = selection();
            if (m != null) {
                try {
                    controller.liberer(m.id());
                    charger();
                    Ui.info(I18n.get("materiel.msg.released"));
                } catch (Exception ex) {
                    Ui.erreur(ex);
                }
            }
        });
        actualiser.setOnAction(e -> charger());
        HBox boutons = new HBox(8, ajouter, modifier, supprimer, attribuer, liberer, actualiser);
        boutons.getStyleClass().add("stock-actions");
        VBox tableauPanel = new VBox(15, Ui.labelChamp(I18n.get("materiel.section.inventory")), recherche, tableau, boutons);
        tableauPanel.getStyleClass().add("panel");
        getChildren().addAll(titres, indicateurs, tableauPanel);
        charger();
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
        TableColumn<Materiel, String> c = new TableColumn<>(titre);
        c.setCellValueFactory(r -> new SimpleStringProperty(fn.apply(r.getValue())));
        return c;
    }

    private Materiel selection() {
        Materiel m = tableau.getSelectionModel().getSelectedItem();
        if (m == null) Ui.info(I18n.get("materiel.msg.select"));
        return m;
    }

    private void charger() {
        try {
            List<Materiel> data = controller.lister();
            materiels.setAll(data);
            total.setText(String.valueOf(data.size()));
            disponible.setText(String.valueOf(data.stream().filter(Materiel::disponible).count()));
            affecte.setText(String.valueOf(data.stream().filter(m -> !m.disponible()).count()));
        } catch (Exception e) {
            Ui.erreur(e);
        }
    }

    private void formulaire(Materiel materiel) {
        String[] v = Ui.formulaire(
                materiel == null ? I18n.get("materiel.dialog.add") : I18n.get("materiel.dialog.edit"),
                new String[]{
                        I18n.get("materiel.field.name"),
                        I18n.get("materiel.field.ref"),
                        I18n.get("materiel.field.state")
                },
                materiel == null
                        ? new String[]{"", "", I18n.get("materiel.field.good_state")}
                        : new String[]{materiel.nom(), materiel.reference(), materiel.etat()});
        if (v == null) return;
        try {
            if (materiel == null) controller.ajouter(v[0], v[1], v[2]);
            else controller.modifier(materiel.id(), v[0], v[1], v[2]);
            charger();
            ToastNotification.show(tableau, materiel == null
                    ? I18n.get("materiel.toast.added") : I18n.get("materiel.toast.updated"));
        } catch (Exception e) {
            Ui.erreur(e);
        }
    }
}
