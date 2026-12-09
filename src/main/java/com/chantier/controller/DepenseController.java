package com.chantier.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.*;

import com.chantier.model.Depense;
import com.chantier.service.DepenseService;
import com.chantier.util.DatabaseException;
import com.chantier.util.UserSession;
import com.chantier.view.TableContextMenuSupport;

import java.math.BigDecimal;
import java.time.LocalDate;

public class DepenseController {

    @FXML private TextField idChantierField;
    @FXML private TextField idCategorieField;
    @FXML private TextField idUserField;
    @FXML private TextField libelleField;
    @FXML private TextField montantField;
    @FXML private DatePicker datePicker;

    @FXML private TableView<Depense> depenseTable;
    @FXML private Button deleteButton;
    @FXML private TableColumn<Depense, Integer> idColumn;
    @FXML private TableColumn<Depense, String> libelleColumn;
    @FXML private TableColumn<Depense, BigDecimal> montantColumn;
    @FXML private TableColumn<Depense, LocalDate> dateColumn;

    private final DepenseService depenseService = new DepenseService();

    @FXML
    public void initialize() {
        boolean admin = UserSession.getInstance().isAdmin();
        deleteButton.setVisible(admin);
        deleteButton.setManaged(admin);

        idColumn.setCellValueFactory(
            data -> new ReadOnlyObjectWrapper<>(
                data.getValue().getIdDepense()
            )
        );

        libelleColumn.setCellValueFactory(
            data -> new ReadOnlyStringWrapper(
                data.getValue().getLibelle()
            )
        );

        montantColumn.setCellValueFactory(
            data -> new ReadOnlyObjectWrapper<>(
                data.getValue().getMontant()
            )
        );

        dateColumn.setCellValueFactory(
            data -> new ReadOnlyObjectWrapper<>(
                data.getValue().getDateDepense()
            )
        );

        datePicker.setValue(LocalDate.now());
        TableContextMenuSupport.install(
            depenseTable,
            this::afficherDetailsDepense,
            depense -> depenseTable.getSelectionModel().select(depense),
            depense -> {
                depenseTable.getSelectionModel().select(depense);
                supprimer();
            },
            () -> true,
            () -> UserSession.getInstance().isAdmin()
        );

        depenseTable.getSelectionModel()
            .selectedItemProperty()
            .addListener((obs, ancien, depense) -> {

                if (depense != null) {
                    idChantierField.setText(
                        String.valueOf(depense.getIdChantier())
                    );

                    idCategorieField.setText(
                        String.valueOf(depense.getIdCategorie())
                    );

                    idUserField.setText(
                        String.valueOf(depense.getIdUser())
                    );

                    idUserField.setDisable(true);

                    libelleField.setText(depense.getLibelle());

                    montantField.setText(
                        depense.getMontant().toString()
                    );

                    datePicker.setValue(depense.getDateDepense());
                }
            });

        actualiser();
    }

    private int lireId(TextField champ, String nom) {

        try {
            int valeur = Integer.parseInt(champ.getText().trim());

            if (valeur <= 0) {
                throw new NumberFormatException();
            }

            return valeur;

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                nom + " doit Ãªtre un entier positif."
            );
        }
    }

    private Depense lireFormulaire() {

        String libelle = libelleField.getText().trim();

        if (libelle.isEmpty()) {
            throw new IllegalArgumentException(
                "Le libellÃ© est obligatoire."
            );
        }

        if (datePicker.getValue() == null) {
            throw new IllegalArgumentException(
                "Choisis une date."
            );
        }

        BigDecimal montant;

        try {
            montant = new BigDecimal(
                montantField.getText().trim().replace(",", ".")
            );

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                "Le montant doit Ãªtre un nombre valide."
            );
        }

        if (montant.signum() <= 0) {
            throw new IllegalArgumentException(
                "Le montant doit Ãªtre supÃ©rieur Ã  zÃ©ro."
            );
        }

        Depense depense = new Depense();

        depense.setIdChantier(
            lireId(idChantierField, "ID chantier")
        );

        depense.setIdCategorie(
            lireId(idCategorieField, "ID catÃ©gorie")
        );

        depense.setIdUser(
            lireId(idUserField, "ID utilisateur")
        );

        depense.setLibelle(libelle);
        depense.setMontant(montant);
        depense.setDateDepense(datePicker.getValue());

        return depense;
    }

    @FXML
    private void ajouter() {

        try {
            Depense depense = lireFormulaire();

            boolean succes = depenseService.ajouter(
                depense,
                depense.getIdUser()
            );

            if (succes) {
                afficherInfo("DÃ©pense ajoutÃ©e avec succÃ¨s.");
                effacer();
                actualiser();

            } else {
                afficherErreur(
                    "Ajout impossible. VÃ©rifie les IDs dans MySQL."
                );
            }

        } catch (IllegalArgumentException | DatabaseException e) {
            afficherErreur(e.getMessage());
        }
    }

    @FXML
    private void modifier() {

        Depense selection =
            depenseTable.getSelectionModel().getSelectedItem();

        if (selection == null) {
            afficherErreur(
                "SÃ©lectionne une dÃ©pense dans le tableau."
            );
            return;
        }

        try {
            Depense depense = lireFormulaire();

            depense.setIdDepense(selection.getIdDepense());

            boolean succes = depenseService.modifier(depense);

            if (succes) {
                afficherInfo("DÃ©pense modifiÃ©e avec succÃ¨s.");
                effacer();
                actualiser();

            } else {
                afficherErreur("Modification impossible.");
            }

        } catch (IllegalArgumentException | DatabaseException e) {
            afficherErreur(e.getMessage());
        }
    }

    @FXML
    private void supprimer() {

        Depense selection =
            depenseTable.getSelectionModel().getSelectedItem();

        if (selection == null) {
            afficherErreur(
                "SÃ©lectionne une dÃ©pense Ã  supprimer."
            );
            return;
        }

        Alert confirmation = new Alert(
            Alert.AlertType.CONFIRMATION,
            "Supprimer cette dÃ©pense ?",
            ButtonType.OK,
            ButtonType.CANCEL
        );

        confirmation.setHeaderText("Confirmation");
        TableContextMenuSupport.styleDialog(confirmation);

        if (confirmation.showAndWait()
                .orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        try {
            if (depenseService.supprimer(selection.getIdDepense())) {
                afficherInfo("Dépense supprimée avec succès.");
                effacer();
                actualiser();
            } else {
                afficherErreur("Suppression impossible.");
            }
        } catch (DatabaseException | SecurityException exception) {
            afficherErreur(exception.getMessage());
        }
    }

    @FXML
    private void actualiser() {

        try {
            depenseTable.setItems(
                FXCollections.observableArrayList(
                    depenseService.afficherToutes()
                )
            );
        } catch (DatabaseException exception) {
            afficherErreur(exception.getMessage());
        }
    }

    @FXML
    private void filtrerParChantier() {

        try {
            int idChantier = lireId(
                idChantierField,
                "ID chantier"
            );

            depenseTable.setItems(
                FXCollections.observableArrayList(
                    depenseService.afficherParChantier(idChantier)
                )
            );

        } catch (IllegalArgumentException | DatabaseException e) {
            afficherErreur(e.getMessage());
        }
    }

    @FXML
    private void effacer() {

        depenseTable.getSelectionModel().clearSelection();

        idChantierField.clear();
        idCategorieField.clear();
        idUserField.clear();
        idUserField.setDisable(false);

        libelleField.clear();
        montantField.clear();
        datePicker.setValue(LocalDate.now());
    }

    private void afficherErreur(String message) {

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Gestion des dÃ©penses");
        alert.setHeaderText(null);
        alert.setContentText(message);
        TableContextMenuSupport.styleDialog(alert);
        alert.showAndWait();
    }

    private void afficherInfo(String message) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Gestion des dÃ©penses");
        alert.setHeaderText(null);
        alert.setContentText(message);
        TableContextMenuSupport.styleDialog(alert);
        alert.showAndWait();
    }

    private void afficherDetailsDepense(Depense depense) {
        Alert details = new Alert(Alert.AlertType.INFORMATION);
        details.setTitle("Détails de la dépense");
        details.setHeaderText(depense.getLibelle());
        details.setContentText(
            "Montant : " + depense.getMontant() + " DH"
                + "\nDate : " + depense.getDateDepense()
                + "\nChantier : " + depense.getIdChantier()
                + "\nCatégorie : " + depense.getIdCategorie()
                + "\nUtilisateur : " + depense.getIdUser()
        );
        TableContextMenuSupport.styleDialog(details);
        details.showAndWait();
    }
}
