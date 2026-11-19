
package com.chantier.controller;

import com.chantier.dao.OuvrierDAO;
import com.chantier.model.Ouvrier;
import com.chantier.model.Qualification;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class OuvrierController {

    @FXML private TextField nomField;
    @FXML private TextField prenomField;
    @FXML private TextField cinField;
    @FXML private TextField telephoneField;
    @FXML private TextField salaireField;

    @FXML private ComboBox<Qualification> qualificationCombo;
    @FXML private CheckBox actifCheck;

    @FXML private TableView<Ouvrier> ouvrierTable;

    @FXML private TableColumn<Ouvrier, Integer> idColumn;
    @FXML private TableColumn<Ouvrier, String> nomColumn;
    @FXML private TableColumn<Ouvrier, String> prenomColumn;
    @FXML private TableColumn<Ouvrier, String> cinColumn;
    @FXML private TableColumn<Ouvrier, String> telephoneColumn;
    @FXML private TableColumn<Ouvrier, Double> salaireColumn;
    @FXML private TableColumn<Ouvrier, String> qualificationColumn;
    @FXML private TableColumn<Ouvrier, Boolean> actifColumn;

    private final OuvrierDAO ouvrierDAO = new OuvrierDAO();

    private final ObservableList<Ouvrier> listeOuvriers =
            FXCollections.observableArrayList();

    private final ObservableList<Qualification> listeQualifications =
            FXCollections.observableArrayList();

    // Connexion MySQL
    // A adapter avec DBConnection du membre 1
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/gestion_de_chantier",
                "root",
                "abdellah"
        );
    }

    @FXML
    public void initialize() {

        idColumn.setCellValueFactory(
                new PropertyValueFactory<>("idOuvrier"));

        nomColumn.setCellValueFactory(
                new PropertyValueFactory<>("nom"));

        prenomColumn.setCellValueFactory(
                new PropertyValueFactory<>("prenom"));

        cinColumn.setCellValueFactory(
                new PropertyValueFactory<>("cin"));

        telephoneColumn.setCellValueFactory(
                new PropertyValueFactory<>("telephone"));

        salaireColumn.setCellValueFactory(
                new PropertyValueFactory<>("salaireJour"));

        actifColumn.setCellValueFactory(
                new PropertyValueFactory<>("actif"));

        qualificationColumn.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleStringProperty(
                        String.valueOf(
                                cell.getValue().getIdQualification()
                        )
                )
        );

        ouvrierTable.setItems(listeOuvriers);

        chargerQualifications();
        afficherOuvriers();
    }

    // Charger les qualifications
    private void chargerQualifications() {

        String sql = "SELECT id_qualification, libelle FROM qualification";

        listeQualifications.clear();

        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                listeQualifications.add(
                        new Qualification(
                                rs.getInt("id_qualification"),
                                rs.getString("libelle")
                        )
                );
            }

            qualificationCombo.setItems(listeQualifications);

        } catch (SQLException e) {
            afficherErreur("Erreur de chargement des qualifications", e);
        }
    }

    // Afficher les ouvriers
    @FXML
    public void afficherOuvriers() {

        listeOuvriers.clear();

        try (Connection connection = getConnection()) {
            listeOuvriers.addAll(
                    ouvrierDAO.afficherTous(connection)
            );

        } catch (SQLException e) {
            afficherErreur("Erreur de chargement des ouvriers", e);
        }
    }

    // Ajouter un ouvrier
    @FXML
    public void ajouterOuvrier() {

        if (!champsValides()) {
            return;
        }

        Qualification qualification =
                qualificationCombo.getValue();

        Ouvrier ouvrier = new Ouvrier(
                0,
                nomField.getText().trim(),
                prenomField.getText().trim(),
                cinField.getText().trim(),
                telephoneField.getText().trim(),
                Double.parseDouble(salaireField.getText().trim()),
                qualification.getIdQualification(),
                actifCheck.isSelected()
        );

        try (Connection connection = getConnection()) {

            if (ouvrierDAO.ajouter(connection, ouvrier)) {
                afficherMessage("Ouvrier ajoutÃ© avec succÃ¨s.");
                viderChamps();
                afficherOuvriers();
            }

        } catch (SQLException e) {
            afficherErreur("Erreur lors de l'ajout", e);
        }
    }

    // Modifier un ouvrier
    @FXML
    public void modifierOuvrier() {

        Ouvrier selection = ouvrierTable.getSelectionModel()
                .getSelectedItem();

        if (selection == null) {
            afficherMessage("SÃ©lectionnez un ouvrier.");
            return;
        }

        if (!champsValides()) {
            return;
        }

        Qualification qualification =
                qualificationCombo.getValue();

        selection.setNom(nomField.getText().trim());
        selection.setPrenom(prenomField.getText().trim());
        selection.setCin(cinField.getText().trim());
        selection.setTelephone(telephoneField.getText().trim());
        selection.setSalaireJour(
                Double.parseDouble(salaireField.getText().trim()));
        selection.setIdQualification(
                qualification.getIdQualification());
        selection.setActif(actifCheck.isSelected());

        try (Connection connection = getConnection()) {

            if (ouvrierDAO.modifier(connection, selection)) {
                afficherMessage("Ouvrier modifiÃ© avec succÃ¨s.");
                viderChamps();
                afficherOuvriers();
            }

        } catch (SQLException e) {
            afficherErreur("Erreur lors de la modification", e);
        }
    }

    // Supprimer un ouvrier
    @FXML
    public void supprimerOuvrier() {

        Ouvrier selection = ouvrierTable.getSelectionModel()
                .getSelectedItem();

        if (selection == null) {
            afficherMessage("SÃ©lectionnez un ouvrier.");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Confirmation");
        confirmation.setHeaderText("Supprimer cet ouvrier ?");
        confirmation.setContentText(selection.getNom());

        if (confirmation.showAndWait().orElse(ButtonType.CANCEL)
                == ButtonType.OK) {

            try (Connection connection = getConnection()) {

                if (ouvrierDAO.supprimer(
                        connection, selection.getIdOuvrier())) {

                    afficherMessage("Ouvrier supprimÃ©.");
                    viderChamps();
                    afficherOuvriers();
                }

            } catch (SQLException e) {
                afficherErreur("Erreur lors de la suppression", e);
            }
        }
    }

    // SÃ©lectionner un ouvrier dans le tableau
    @FXML
    public void selectionnerOuvrier() {

        Ouvrier selection = ouvrierTable.getSelectionModel()
                .getSelectedItem();

        if (selection == null) {
            return;
        }

        nomField.setText(selection.getNom());
        prenomField.setText(selection.getPrenom());
        cinField.setText(selection.getCin());
        telephoneField.setText(selection.getTelephone());

        salaireField.setText(
                String.valueOf(selection.getSalaireJour()));

        actifCheck.setSelected(selection.isActif());

        for (Qualification q : listeQualifications) {
            if (q.getIdQualification()
                    == selection.getIdQualification()) {
                qualificationCombo.setValue(q);
                break;
            }
        }
    }

    // Vider les champs
    @FXML
    public void viderChamps() {

        nomField.clear();
        prenomField.clear();
        cinField.clear();
        telephoneField.clear();
        salaireField.clear();

        qualificationCombo.getSelectionModel().clearSelection();
        actifCheck.setSelected(true);

        ouvrierTable.getSelectionModel().clearSelection();
    }

    // VÃ©rifier les champs
    private boolean champsValides() {

        if (nomField.getText().isBlank()
                || prenomField.getText().isBlank()
                || cinField.getText().isBlank()
                || telephoneField.getText().isBlank()
                || salaireField.getText().isBlank()
                || qualificationCombo.getValue() == null) {

            afficherMessage("Remplissez tous les champs.");
            return false;
        }

        try {
            double salaire = Double.parseDouble(
                    salaireField.getText().trim());

            if (salaire < 0) {
                afficherMessage("Le salaire doit Ãªtre positif.");
                return false;
            }

        } catch (NumberFormatException e) {
            afficherMessage("Le salaire doit Ãªtre un nombre valide.");
            return false;
        }

        return true;
    }

    private void afficherMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void afficherErreur(String message, Exception e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Erreur");
        alert.setHeaderText(message);
        alert.setContentText(e.getMessage());
        alert.showAndWait();
    }
}

