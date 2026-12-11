package com.chantier.stock.view;

import com.chantier.model.Utilisateur;
import com.chantier.stock.controller.StockController;
import com.chantier.stock.model.Choix;
import com.chantier.stock.model.Materiau;
import com.chantier.stock.model.MouvementStock;
import com.chantier.util.I18n;
import com.chantier.util.SessionManager;
import com.chantier.util.UserSession;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

public class StockView extends VBox {
    private final StockController controller = new StockController();
    private final TableView<Materiau> tableau = new TableView<>();
    private final javafx.collections.ObservableList<Materiau> materiaux = FXCollections.observableArrayList();
    private final TextField recherche = new TextField();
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

    public StockView() {
        getStyleClass().addAll("stock-page", "dashboard-page");
        setFillWidth(true);
        VBox titres = new VBox(5, Ui.titre(I18n.get("stock.title")), Ui.sousTitre(I18n.get("stock.subtitle")));
        titres.getStyleClass().add("stock-heading");

        HBox indicateurs = new HBox(12,
                carte(I18n.get("stock.kpi.total"), nbMateriaux),
                carte(I18n.get("stock.kpi.normal"), nbDisponibles),
                carte(I18n.get("stock.kpi.low"), nbFaibles)
        );
        indicateurs.getStyleClass().add("summary-row");
        indicateurs.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));

        TableColumn<Materiau, String> etat = colonne(I18n.get("stock.col.status"),
                m -> m.sousSeuil() ? "Stock faible" : "Normal");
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
                        "Normal".equals(value) ? "status-active" : "status-warning");
                setGraphic(badge);
                setText(null);
            }
        });
        tableau.getColumns().addAll(List.of(
                colonne(I18n.get("stock.col.id"), m -> "" + m.id()),
                colonne(I18n.get("stock.col.material"), Materiau::nom),
                colonne(I18n.get("stock.col.unit"), Materiau::unite),
                colonne(I18n.get("stock.col.stock"), m -> m.quantiteStock().toPlainString()),
                colonne(I18n.get("stock.col.threshold"), m -> m.seuilMinimum().toPlainString()),
                colonne(I18n.get("stock.col.price"), m -> m.prixUnitaire().toPlainString()),
                etat));
        tableau.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableau.getStyleClass().add("data-table");
        tableau.setPlaceholder(Ui.sousTitre(I18n.get("stock.empty")));
        tableau.setMinHeight(350);
        tableau.setPrefHeight(440);
        recherche.setPromptText(I18n.get("stock.search"));
        Ui.input(recherche);
        TableContextMenuSupport.installSearch(tableau, recherche, materiaux,
                m -> m.nom() + " " + m.unite() + " " + m.quantiteStock() + " " + m.seuilMinimum());
        tableau.getSelectionModel().selectedItemProperty().addListener((obs, old, now) -> {
            if (now != null) {
                materiauMouvement.setValue(now);
                chargerHistorique(now.id());
            }
        });
        TableContextMenuSupport.install(
                tableau,
                materiau -> Ui.info(I18n.format("stock.details",
                        materiau.nom(), materiau.unite(), materiau.quantiteStock(),
                        materiau.seuilMinimum(), materiau.prixUnitaire(), I18n.currencyUnit())),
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
        ajouter.setOnAction(e -> formulaireMateriau(null));
        modifier.setOnAction(e -> {
            var m = tableau.getSelectionModel().getSelectedItem();
            if (m != null) formulaireMateriau(m);
            else Ui.info(I18n.get("stock.msg.select"));
        });
        supprimer.setOnAction(e -> supprimerMateriau());
        actualiser.setOnAction(e -> charger());
        HBox actions = new HBox(8, ajouter, modifier, supprimer, actualiser);
        actions.getStyleClass().add("stock-actions");
        VBox liste = new VBox(12, titreSection(I18n.get("stock.section.list")), recherche, tableau, actions);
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
        } catch (Exception ex) {
            Ui.erreur(ex);
        }
        Utilisateur connecte = SessionManager.getUtilisateur();
        utilisateur.setText(connecte == null ? I18n.get("stock.user.disconnected") : connecte.getNom());
        fournisseur.setPromptText(I18n.get("stock.form.supplier_prompt"));
        Button enregistrer = new Button(I18n.get("stock.btn.save_movement"));
        Ui.button(enregistrer, "btn-primary");
        enregistrer.setMaxWidth(Double.MAX_VALUE);
        enregistrer.setOnAction(e -> mouvement());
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
        getChildren().addAll(titres, indicateurs, contenu);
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
        Label l = new Label(titre);
        l.getStyleClass().add("section-title");
        return l;
    }

    private TableColumn<Materiau, String> colonne(String titre, Function<Materiau, String> value) {
        TableColumn<Materiau, String> c = new TableColumn<>(titre);
        c.setCellValueFactory(r -> new SimpleStringProperty(value.apply(r.getValue())));
        return c;
    }

    private void charger() {
        try {
            List<Materiau> data = controller.lister();
            materiaux.setAll(data);
            materiauMouvement.setItems(FXCollections.observableArrayList(data));
            if (!data.isEmpty()) materiauMouvement.setValue(data.get(0));
            nbMateriaux.setText(String.valueOf(data.size()));
            nbFaibles.setText(String.valueOf(data.stream().filter(Materiau::sousSeuil).count()));
            nbDisponibles.setText(String.valueOf(data.stream().filter(m -> !m.sousSeuil()).count()));
        } catch (Exception e) {
            Ui.erreur(e);
        }
    }

    private void formulaireMateriau(Materiau existing) {
        String[] valeurs = Ui.formulaire(
                existing == null ? I18n.get("stock.dialog.add") : I18n.get("stock.dialog.edit"),
                new String[]{
                        I18n.get("stock.field.name"),
                        I18n.get("stock.field.unit"),
                        I18n.get("stock.field.threshold"),
                        I18n.get("stock.field.unit_price")
                },
                existing == null ? new String[]{"", "sac", "10", "0"} :
                        new String[]{existing.nom(), existing.unite(),
                                existing.seuilMinimum().toPlainString(), existing.prixUnitaire().toPlainString()});
        if (valeurs == null) return;
        try {
            if (existing == null) controller.ajouter(valeurs[0], valeurs[1], valeurs[2], valeurs[3]);
            else controller.modifier(existing.id(), valeurs[0], valeurs[1], valeurs[2], valeurs[3]);
            charger();
            ToastNotification.show(tableau, existing == null
                    ? I18n.get("stock.toast.added") : I18n.get("stock.toast.updated"));
        } catch (Exception e) {
            Ui.erreur(e);
        }
    }

    private void supprimerMateriau() {
        Materiau m = tableau.getSelectionModel().getSelectedItem();
        if (m == null) {
            Ui.info(I18n.get("stock.msg.select_delete"));
            return;
        }
        if (!Ui.confirmer(I18n.format("stock.msg.delete_confirm", m.nom()))) return;
        try {
            controller.supprimer(m.id());
            charger();
            ToastNotification.show(tableau, I18n.get("stock.toast.deleted"));
        } catch (Exception e) {
            Ui.erreur(e);
        }
    }

    private void mouvement() {
        Materiau m = materiauMouvement.getValue();
        if (m == null) {
            Ui.info(I18n.get("stock.msg.select"));
            return;
        }
        try {
            Utilisateur connecte = SessionManager.getUtilisateur();
            if (connecte == null) throw new IllegalStateException(I18n.get("stock.msg.login_required"));
            Choix choisi = chantier.getValue();
            Materiau maj = controller.mouvement(m.id(), type.getValue(), quantite.getText(),
                    choisi == null ? "" : Integer.toString(choisi.id()),
                    fournisseur.getText(), Integer.toString(connecte.getIdUser()));
            charger();
            chargerHistorique(m.id());
            quantite.setText("1");
            fournisseur.clear();
            if (maj.sousSeuil()) {
                Ui.info(I18n.format("stock.msg.movement_low", maj.quantiteStock(), maj.unite()));
            } else {
                Ui.info(I18n.format("stock.msg.movement_ok", maj.quantiteStock(), maj.unite()));
            }
        } catch (Exception e) {
            Ui.erreur(e);
        }
    }

    private void chargerHistorique(int id) {
        try {
            StringBuilder sb = new StringBuilder();
            for (MouvementStock m : controller.historique(id)) {
                sb.append(m.date()).append(" · ")
                        .append(I18n.translateStatus(m.type().name()))
                        .append(" · ").append(m.quantite()).append("\n");
            }
            historique.setText(sb.toString());
        } catch (Exception e) {
            historique.setText(I18n.format("stock.history.error", e.getMessage()));
        }
    }
}
