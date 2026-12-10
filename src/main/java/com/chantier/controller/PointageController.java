
package com.chantier.controller;

import com.chantier.model.Pointage;
import com.chantier.model.Ouvrier;
import com.chantier.service.PointageService;
import com.chantier.util.DatabaseException;
import com.chantier.util.UserSession;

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

        statutColumn.setCellValueFactory(
                new PropertyValueFactory<>("statut"));

        heuresColumn.setCellValueFactory(
                new PropertyValueFactory<>("heures"));

        pointageTable.setItems(liste);

        // Selection automatique d'une ligne
        pointageTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, ancienneValeur, nouvelleValeur) -> {
                    if (nouvelleValeur != null) {
                        remplirChamps(nouvelleValeur);
                    }
                });

        // Statuts disponibles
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
            erreur("Chargement des ouvriers", e);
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
            erreur("Chargement des chantiers", e);
        }
    }

    @FXML
    public void afficherPointages() {
        try {
            liste.setAll(pointageService.afficherTous());
        } catch (DatabaseException | IllegalArgumentException e) {
            erreur("Chargement des pointages", e);
        }
    }

    @FXML
    public void ajouterPointage() {

        if (!valider()) return;

        if (UserSession.getInstance().getUtilisateur() == null) {
            message("Aucun utilisateur connecté.");
            return;
        }

        Pointage p = construirePointage();

        try {
            if (pointageService.ajouter(p)) {
                message("Pointage ajouté avec succès.");
                afficherPointages();
                viderChamps();
            } else {
                message("L'ajout du pointage a échoué.");
            }

        } catch (DatabaseException | IllegalArgumentException e) {
            erreur("Ajout du pointage", e);
        }
    }

    @FXML
    public void modifierPointage() {

        Pointage selection =
                pointageTable.getSelectionModel().getSelectedItem();

        if (selection == null) {
            message("Sélectionnez un pointage.");
            return;
        }

        if (!valider()) return;

        if (UserSession.getInstance().getUtilisateur() == null) {
            message("Aucun utilisateur connecté.");
            return;
        }

        Pointage p = construirePointage();
        p.setIdPointage(selection.getIdPointage());

        try {
            if (pointageService.modifier(p)) {
                message("Pointage modifié avec succès.");
                afficherPointages();
                viderChamps();
            } else {
                message("La modification a échoué.");
            }

        } catch (DatabaseException | IllegalArgumentException e) {
            erreur("Modification du pointage", e);
        }
    }

    @FXML
    public void supprimerPointage() {

        Pointage selection =
                pointageTable.getSelectionModel().getSelectedItem();

        if (selection == null) {
            message("Sélectionnez un pointage.");
            return;
        }

        Alert confirmation =
                new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle("Confirmation");
        confirmation.setHeaderText("Suppression du pointage");
        confirmation.setContentText(
                "Voulez-vous vraiment supprimer ce pointage ?"
        );

        if (confirmation.showAndWait().orElse(ButtonType.CANCEL)
                != ButtonType.OK) {
            return;
        }

        try {
            if (pointageService.supprimer(selection.getIdPointage())) {

                message("Pointage supprimé avec succès.");
                afficherPointages();
                viderChamps();

            } else {
                message("La suppression a échoué.");
            }

        } catch (DatabaseException | IllegalArgumentException e) {
            erreur("Suppression du pointage", e);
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

        Pointage p =
                pointageTable.getSelectionModel().getSelectedItem();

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

            message("Remplissez tous les champs.");
            return false;
        }

        if (datePicker.getValue().isAfter(LocalDate.now())) {
            message("La date du pointage ne peut pas être dans le futur.");
            return false;
        }

        BigDecimal heures;

        try {
            heures = new BigDecimal(
                    heuresField.getText().trim().replace(',', '.')
            );

        } catch (NumberFormatException e) {
            message("Nombre d'heures invalide.");
            return false;
        }

        if (heures.compareTo(BigDecimal.ZERO) < 0
                || heures.compareTo(new BigDecimal("24")) > 0) {

            message("Les heures doivent être entre 0 et 24.");
            return false;
        }

        if ("Absent".equals(statutCombo.getValue())
                && heures.compareTo(BigDecimal.ZERO) != 0) {

            message("Un ouvrier absent doit avoir 0 heure.");
            return false;
        }

        return true;
    }

    private void message(String texte) {
        new Alert(
                Alert.AlertType.INFORMATION,
                texte
        ).showAndWait();
    }

    private void erreur(String titre, Exception e) {

        new Alert(
                Alert.AlertType.ERROR,
                titre + " : " + e.getMessage()
        ).showAndWait();
    }
}
