
package com.chantier.controller;

import com.chantier.dao.PointageDAO;
import com.chantier.dao.OuvrierDAO;
import com.chantier.model.Pointage;
import com.chantier.model.Ouvrier;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.SessionManager;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;

public class PointageController {

    @FXML private ComboBox<Ouvrier> ouvrierCombo;
    @FXML private ComboBox<Integer> chantierCombo;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<String> statutCombo;
    @FXML private TextField heuresField;

    @FXML private TableView<Pointage> pointageTable;
    @FXML private TableColumn<Pointage, Integer> idColumn;
    @FXML private TableColumn<Pointage, String> ouvrierColumn;
    @FXML private TableColumn<Pointage, String> chantierColumn;
    @FXML private TableColumn<Pointage, LocalDate> dateColumn;
    @FXML private TableColumn<Pointage, String> statutColumn;
    @FXML private TableColumn<Pointage, BigDecimal> heuresColumn;

    private final PointageDAO pointageDAO = new PointageDAO();
    private final OuvrierDAO ouvrierDAO = new OuvrierDAO();

    private final ObservableList<Pointage> liste =
            FXCollections.observableArrayList();

    private Connection getConnection() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    @FXML
    public void initialize() {

        idColumn.setCellValueFactory(
                new PropertyValueFactory<>("idPointage"));

        ouvrierColumn.setCellValueFactory(
                new PropertyValueFactory<>("nomOuvrier"));

        chantierColumn.setCellValueFactory(
                new PropertyValueFactory<>("nomChantier"));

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
        try (Connection c = getConnection()) {

            ouvrierCombo.setItems(
                    FXCollections.observableArrayList(
                            ouvrierDAO.afficherTous(c)
                    )
            );

        } catch (SQLException e) {
            erreur("Chargement des ouvriers", e);
        }
    }

    private void chargerChantiers() {
        try (Connection c = getConnection()) {

            chantierCombo.setItems(
                    FXCollections.observableArrayList(
                            pointageDAO.afficherIdsChantiers(c)
                    )
            );

        } catch (SQLException e) {
            erreur("Chargement des chantiers", e);
        }
    }

    @FXML
    public void afficherPointages() {
        try (Connection c = getConnection()) {

            liste.setAll(pointageDAO.afficherTous(c));

        } catch (SQLException e) {
            erreur("Chargement des pointages", e);
        }
    }

    @FXML
    public void ajouterPointage() {

        if (!valider()) return;

        if (SessionManager.getUtilisateur() == null) {
            message("Aucun utilisateur connecté.");
            return;
        }

        Pointage p = construirePointage();

        try (Connection c = getConnection()) {

            if (pointageDAO.ajouter(c, p)) {
                message("Pointage ajouté avec succès.");
                afficherPointages();
                viderChamps();
            } else {
                message("L'ajout du pointage a échoué.");
            }

        } catch (SQLException e) {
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

        if (SessionManager.getUtilisateur() == null) {
            message("Aucun utilisateur connecté.");
            return;
        }

        Pointage p = construirePointage();
        p.setIdPointage(selection.getIdPointage());

        try (Connection c = getConnection()) {

            if (pointageDAO.modifier(c, p)) {
                message("Pointage modifié avec succès.");
                afficherPointages();
                viderChamps();
            } else {
                message("La modification a échoué.");
            }

        } catch (SQLException e) {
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

        try (Connection c = getConnection()) {

            if (pointageDAO.supprimer(
                    c, selection.getIdPointage())) {

                message("Pointage supprimé avec succès.");
                afficherPointages();
                viderChamps();

            } else {
                message("La suppression a échoué.");
            }

        } catch (SQLException e) {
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
                SessionManager.getUtilisateur().getIdUser(),
                datePicker.getValue(),
                statutCombo.getValue(),
                new BigDecimal(heuresField.getText().trim())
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
