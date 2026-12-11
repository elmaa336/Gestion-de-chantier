package com.chantier.controller;

import com.chantier.model.Ouvrier;
import com.chantier.model.Pointage;
import com.chantier.service.PointageService;
import com.chantier.util.DatabaseException;
import com.chantier.util.I18n;
import com.chantier.util.UserSession;
import com.chantier.view.TableContextMenuSupport;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;
import java.time.LocalDate;

public class PointageController {

    @FXML private ComboBox<Ouvrier> ouvrierCombo;
    @FXML private ComboBox<Integer> chantierCombo;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<String> statutCombo;
    @FXML private TextField heuresField;

    @FXML private TableView<Pointage> pointageTable;
    @FXML private TableColumn<Pointage, Integer> idColumn;
    @FXML private TableColumn<Pointage, Integer> ouvrierColumn;
    @FXML private TableColumn<Pointage, Integer> chantierColumn;
    @FXML private TableColumn<Pointage, LocalDate> dateColumn;
    @FXML private TableColumn<Pointage, String> statutColumn;
    @FXML private TableColumn<Pointage, BigDecimal> heuresColumn;

    private final PointageService pointageService = new PointageService();

    private final ObservableList<Pointage> liste =
            FXCollections.observableArrayList();

    @FXML
    public void initialize() {

        idColumn.setCellValueFactory(
                new PropertyValueFactory<>("idPointage"));

        ouvrierColumn.setCellValueFactory(
                new PropertyValueFactory<>("idOuvrier"));

        chantierColumn.setCellValueFactory(
                new PropertyValueFactory<>("idChantier"));

        dateColumn.setCellValueFactory(
                new PropertyValueFactory<>("datePointage"));
        dateColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setText(empty || date == null ? null : I18n.formatDate(date));
            }
        });

        statutColumn.setCellValueFactory(
                new PropertyValueFactory<>("statut"));
        statutColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String statut, boolean empty) {
                super.updateItem(statut, empty);
                setText(empty || statut == null ? null : I18n.translateStatus(statut));
            }
        });

        heuresColumn.setCellValueFactory(
                new PropertyValueFactory<>("heures"));

        pointageTable.setPlaceholder(new Label(I18n.get("common.table.empty")));
        pointageTable.setItems(liste);

        pointageTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, ancienneValeur, nouvelleValeur) -> {
                    if (nouvelleValeur != null) {
                        remplirChamps(nouvelleValeur);
                    }
                });

        I18n.configureStatusCombo(statutCombo);
        statutCombo.setItems(FXCollections.observableArrayList(
                "Present",
                "Absent"
        ));

        statutCombo.setValue("Present");

        datePicker.setValue(LocalDate.now());
        heuresField.setText("8");

        chargerOuvriers();
        chargerChantiers();
        afficherPointages();
    }

    private void chargerOuvriers() {
        try {
            ouvrierCombo.setItems(
                    FXCollections.observableArrayList(
                            pointageService.listerOuvriers()
                    )
            );
        } catch (DatabaseException | IllegalArgumentException e) {
            erreur(I18n.get("pointages.error.load_workers"), e);
        }
    }

    private void chargerChantiers() {
        try {
            chantierCombo.setItems(
                    FXCollections.observableArrayList(
                            pointageService.listerIdsChantiers()
                    )
            );
        } catch (DatabaseException | IllegalArgumentException e) {
            erreur(I18n.get("pointages.error.load_sites"), e);
        }
    }

    @FXML
    public void afficherPointages() {
        try {
            liste.setAll(pointageService.afficherTous());
        } catch (DatabaseException | IllegalArgumentException e) {
            erreur(I18n.get("pointages.error.load"), e);
        }
    }

    @FXML
    public void ajouterPointage() {
        if (!valider()) return;

        if (UserSession.getInstance().getUtilisateur() == null) {
            message(I18n.get("pointages.msg.no_user"));
            return;
        }

        Pointage p = construirePointage();

        try {
            if (pointageService.ajouter(p)) {
                message(I18n.get("pointages.msg.added"));
                afficherPointages();
                viderChamps();
            } else {
                message(I18n.get("pointages.msg.add_failed"));
            }

        } catch (DatabaseException | IllegalArgumentException e) {
            erreur(I18n.get("pointages.error.add"), e);
        }
    }

    @FXML
    public void modifierPointage() {
        Pointage selection = pointageTable.getSelectionModel().getSelectedItem();

        if (selection == null) {
            message(I18n.get("pointages.msg.select"));
            return;
        }

        if (!valider()) return;

        if (UserSession.getInstance().getUtilisateur() == null) {
            message(I18n.get("pointages.msg.no_user"));
            return;
        }

        Pointage p = construirePointage();
        p.setIdPointage(selection.getIdPointage());

        try {
            if (pointageService.modifier(p)) {
                message(I18n.get("pointages.msg.updated"));
                afficherPointages();
                viderChamps();
            } else {
                message(I18n.get("pointages.msg.update_failed"));
            }

        } catch (DatabaseException | IllegalArgumentException e) {
            erreur(I18n.get("pointages.error.update"), e);
        }
    }

    @FXML
    public void supprimerPointage() {
        Pointage selection = pointageTable.getSelectionModel().getSelectedItem();

        if (selection == null) {
            message(I18n.get("pointages.msg.select"));
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle(I18n.get("common.confirmation"));
        confirmation.setHeaderText(I18n.get("pointages.delete.header"));
        confirmation.setContentText(I18n.get("pointages.delete.content"));
        TableContextMenuSupport.styleDialog(confirmation);

        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        try {
            if (pointageService.supprimer(selection.getIdPointage())) {
                message(I18n.get("pointages.msg.deleted"));
                afficherPointages();
                viderChamps();
            } else {
                message(I18n.get("pointages.msg.delete_failed"));
            }

        } catch (DatabaseException | IllegalArgumentException e) {
            erreur(I18n.get("pointages.error.delete"), e);
        }
    }

    private void remplirChamps(Pointage p) {
        if (p == null) return;

        for (Ouvrier o : ouvrierCombo.getItems()) {
            if (o.getIdOuvrier() == p.getIdOuvrier()) {
                ouvrierCombo.setValue(o);
                break;
            }
        }

        chantierCombo.setValue(p.getIdChantier());
        datePicker.setValue(p.getDatePointage());
        statutCombo.setValue(p.getStatut());

        heuresField.setText(
                p.getHeures() != null
                        ? p.getHeures().toPlainString()
                        : ""
        );
    }

    @FXML
    public void selectionnerPointage() {
        Pointage p = pointageTable.getSelectionModel().getSelectedItem();
        remplirChamps(p);
    }

    @FXML
    public void viderChamps() {
        ouvrierCombo.getSelectionModel().clearSelection();
        chantierCombo.getSelectionModel().clearSelection();
        datePicker.setValue(LocalDate.now());
        statutCombo.setValue("Present");
        heuresField.setText("8");
        pointageTable.getSelectionModel().clearSelection();
    }

    private Pointage construirePointage() {
        return new Pointage(
                ouvrierCombo.getValue().getIdOuvrier(),
                chantierCombo.getValue(),
                UserSession.getInstance().getUtilisateur().getIdUser(),
                datePicker.getValue(),
                statutCombo.getValue(),
                new BigDecimal(heuresField.getText().trim().replace(',', '.'))
        );
    }

    private boolean valider() {
        if (ouvrierCombo.getValue() == null
                || chantierCombo.getValue() == null
                || datePicker.getValue() == null
                || statutCombo.getValue() == null
                || heuresField.getText() == null
                || heuresField.getText().isBlank()) {

            message(I18n.get("pointages.msg.required"));
            return false;
        }

        if (datePicker.getValue().isAfter(LocalDate.now())) {
            message(I18n.get("pointages.msg.future_date"));
            return false;
        }

        BigDecimal heures;
        try {
            heures = new BigDecimal(heuresField.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            message(I18n.get("pointages.msg.hours_invalid"));
            return false;
        }

        if (heures.compareTo(BigDecimal.ZERO) < 0
                || heures.compareTo(new BigDecimal("24")) > 0) {
            message(I18n.get("pointages.msg.hours_range"));
            return false;
        }

        if ("Absent".equals(statutCombo.getValue())
                && heures.compareTo(BigDecimal.ZERO) != 0) {
            message(I18n.get("pointages.msg.absent_zero"));
            return false;
        }

        return true;
    }

    private void message(String texte) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, texte);
        alert.setTitle(I18n.get("common.info"));
        alert.setHeaderText(null);
        TableContextMenuSupport.styleDialog(alert);
        alert.showAndWait();
    }

    private void erreur(String titre, Exception e) {
        Alert alert = new Alert(Alert.AlertType.ERROR, titre + " : " + e.getMessage());
        alert.setTitle(I18n.get("common.error"));
        alert.setHeaderText(titre);
        TableContextMenuSupport.styleDialog(alert);
        alert.showAndWait();
    }
}
