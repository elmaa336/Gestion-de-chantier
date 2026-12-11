package com.chantier.controller;

import com.chantier.model.Depense;
import com.chantier.service.DepenseService;
import com.chantier.util.DatabaseException;
import com.chantier.util.I18n;
import com.chantier.util.UserSession;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

public class DepenseController {

    @FXML private TextField idChantierField;
    @FXML private TextField idCategorieField;
    @FXML private TextField idUserField;
    @FXML private TextField libelleField;
    @FXML private TextField montantField;
    @FXML private DatePicker datePicker;
    @FXML private TextField searchField;

    @FXML private TableView<Depense> depenseTable;
    @FXML private Button deleteButton;
    @FXML private TableColumn<Depense, Integer> idColumn;
    @FXML private TableColumn<Depense, String> libelleColumn;
    @FXML private TableColumn<Depense, BigDecimal> montantColumn;
    @FXML private TableColumn<Depense, LocalDate> dateColumn;

    private final DepenseService depenseService = new DepenseService();
    private final ObservableList<Depense> depenses = FXCollections.observableArrayList();
    private FilteredList<Depense> filteredDepenses;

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
        dateColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setText(empty || date == null ? null : I18n.formatDate(date));
            }
        });

        datePicker.setValue(LocalDate.now());
        filteredDepenses = new FilteredList<>(depenses, item -> true);
        var sorted = new SortedList<>(filteredDepenses);
        sorted.comparatorProperty().bind(depenseTable.comparatorProperty());
        depenseTable.setItems(sorted);
        searchField.textProperty().addListener((obs, oldValue, newValue) -> {
            String query = newValue == null ? "" : newValue.trim().toLowerCase(Locale.ROOT);
            filteredDepenses.setPredicate(depense -> query.isEmpty() || String.join(" ",
                    String.valueOf(depense.getIdDepense()), depense.getLibelle(),
                    String.valueOf(depense.getIdChantier()), String.valueOf(depense.getIdCategorie()),
                    String.valueOf(depense.getDateDepense()), String.valueOf(depense.getMontant()))
                    .toLowerCase(Locale.ROOT).contains(query));
        });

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
                    idChantierField.setText(String.valueOf(depense.getIdChantier()));
                    idCategorieField.setText(String.valueOf(depense.getIdCategorie()));
                    idUserField.setText(String.valueOf(depense.getIdUser()));
                    idUserField.setDisable(true);
                    libelleField.setText(depense.getLibelle());
                    montantField.setText(depense.getMontant().toString());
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
            marquerInvalide(champ);
            champ.requestFocus();
            throw new IllegalArgumentException(
                I18n.format("depenses.error.positive_int", nom)
            );
        }
    }

    private Depense lireFormulaire() {
        for (Control control : new Control[]{idChantierField, idCategorieField, idUserField,
                libelleField, montantField, datePicker}) {
            control.getStyleClass().remove("input-invalid");
        }

        String libelle = libelleField.getText().trim();
        if (libelle.isEmpty()) {
            marquerInvalide(libelleField);
            libelleField.requestFocus();
            throw new IllegalArgumentException(I18n.get("depenses.error.label_required"));
        }

        if (datePicker.getValue() == null) {
            marquerInvalide(datePicker);
            datePicker.requestFocus();
            throw new IllegalArgumentException(I18n.get("depenses.error.date_required"));
        }

        BigDecimal montant;
        try {
            montant = new BigDecimal(montantField.getText().trim().replace(",", "."));
        } catch (NumberFormatException e) {
            marquerInvalide(montantField);
            montantField.requestFocus();
            throw new IllegalArgumentException(I18n.get("depenses.error.amount_invalid"));
        }

        if (montant.signum() <= 0) {
            marquerInvalide(montantField);
            montantField.requestFocus();
            throw new IllegalArgumentException(I18n.get("depenses.error.amount_positive"));
        }

        Depense depense = new Depense();
        depense.setIdChantier(lireId(idChantierField, I18n.get("depenses.form.site_id")));
        depense.setIdCategorie(lireId(idCategorieField, I18n.get("depenses.form.cat_id")));
        depense.setIdUser(lireId(idUserField, I18n.get("depenses.form.user_id")));
        depense.setLibelle(libelle);
        depense.setMontant(montant);
        depense.setDateDepense(datePicker.getValue());
        return depense;
    }

    @FXML
    private void ajouter() {
        try {
            Depense depense = lireFormulaire();
            boolean succes = depenseService.ajouter(depense, depense.getIdUser());
            if (succes) {
                ToastNotification.show(depenseTable, I18n.get("depenses.toast.added"));
                effacer();
                actualiser();
            } else {
                afficherErreur(I18n.get("depenses.error.add_failed"));
            }
        } catch (IllegalArgumentException | DatabaseException e) {
            afficherErreur(e.getMessage());
        }
    }

    @FXML
    private void modifier() {
        Depense selection = depenseTable.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherErreur(I18n.get("depenses.error.select_edit"));
            return;
        }

        try {
            Depense depense = lireFormulaire();
            depense.setIdDepense(selection.getIdDepense());
            boolean succes = depenseService.modifier(depense);
            if (succes) {
                ToastNotification.show(depenseTable, I18n.get("depenses.toast.updated"));
                effacer();
                actualiser();
            } else {
                afficherErreur(I18n.get("depenses.error.update_failed"));
            }
        } catch (IllegalArgumentException | DatabaseException e) {
            afficherErreur(e.getMessage());
        }
    }

    @FXML
    private void supprimer() {
        if (!UserSession.getInstance().isAdmin()) {
            afficherErreur(I18n.get("depenses.error.delete_admin"));
            return;
        }

        Depense selection = depenseTable.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherErreur(I18n.get("depenses.error.select_delete"));
            return;
        }

        Alert confirmation = new Alert(
            Alert.AlertType.CONFIRMATION,
            I18n.format("depenses.delete.confirm", selection.getLibelle()),
            ButtonType.OK,
            ButtonType.CANCEL
        );
        confirmation.setTitle(I18n.get("common.confirmation"));
        confirmation.setHeaderText(I18n.get("common.confirmation"));
        TableContextMenuSupport.styleDialog(confirmation);

        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        try {
            if (depenseService.supprimer(selection.getIdDepense())) {
                ToastNotification.show(depenseTable, I18n.get("depenses.toast.deleted"));
                effacer();
                actualiser();
            } else {
                afficherErreur(I18n.get("depenses.error.delete_failed"));
            }
        } catch (DatabaseException | SecurityException exception) {
            afficherErreur(exception.getMessage());
        }
    }

    @FXML
    private void actualiser() {
        try {
            depenses.setAll(depenseService.afficherToutes());
        } catch (DatabaseException exception) {
            afficherErreur(exception.getMessage());
        }
    }

    @FXML
    private void filtrerParChantier() {
        try {
            int idChantier = lireId(idChantierField, I18n.get("depenses.form.site_id"));
            depenses.setAll(depenseService.afficherParChantier(idChantier));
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
        for (Control control : new Control[]{idChantierField, idCategorieField, idUserField,
                libelleField, montantField, datePicker}) {
            control.getStyleClass().remove("input-invalid");
        }
    }

    private void afficherErreur(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(I18n.get("depenses.dialog.title"));
        alert.setHeaderText(null);
        alert.setContentText(message);
        TableContextMenuSupport.styleDialog(alert);
        alert.showAndWait();
    }

    private void marquerInvalide(Control control) {
        if (!control.getStyleClass().contains("input-invalid")) {
            control.getStyleClass().add("input-invalid");
        }
    }

    private void afficherDetailsDepense(Depense depense) {
        ToastNotification.show(depenseTable, I18n.format("depenses.details",
                depense.getLibelle(),
                depense.getMontant(),
                I18n.currencyUnit(),
                I18n.formatDate(depense.getDateDepense()),
                depense.getIdChantier(),
                depense.getIdCategorie(),
                depense.getIdUser()));
    }
}
