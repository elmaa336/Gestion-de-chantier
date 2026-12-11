package com.chantier.controller;

import com.chantier.model.Ouvrier;
import com.chantier.model.Qualification;
import com.chantier.service.AffectationService;
import com.chantier.service.OuvrierService;
import com.chantier.util.DatabaseException;
import com.chantier.util.I18n;
import com.chantier.util.UserSession;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import java.util.Locale;

public class OuvrierController {

    @FXML private TextField nomField;
    @FXML private TextField prenomField;
    @FXML private TextField cinField;
    @FXML private TextField telephoneField;
    @FXML private TextField salaireField;

    @FXML private TextField rechercheField;
    @FXML private TextField filterChantierField;
    @FXML private TextField filterTauxPresenceField;

    @FXML private ComboBox<Qualification> qualificationCombo;
    @FXML private CheckBox actifCheck;

    @FXML private ComboBox<Qualification> filtreQualificationCombo;
    @FXML private CheckBox disponiblesCheck;

    @FXML private TableView<Ouvrier> ouvrierTable;
    @FXML private Button deleteButton;
    @FXML private TextField searchField;

    @FXML private TableColumn<Ouvrier, Integer> idColumn;
    @FXML private TableColumn<Ouvrier, String> nomColumn;
    @FXML private TableColumn<Ouvrier, String> prenomColumn;
    @FXML private TableColumn<Ouvrier, String> cinColumn;
    @FXML private TableColumn<Ouvrier, String> telephoneColumn;
    @FXML private TableColumn<Ouvrier, Double> salaireColumn;
    @FXML private TableColumn<Ouvrier, String> qualificationColumn;
    @FXML private TableColumn<Ouvrier, Boolean> actifColumn;

    private final OuvrierService ouvrierService = new OuvrierService();
    private final AffectationService affectationService = new AffectationService();

    private final ObservableList<Ouvrier> listeOuvriers =
            FXCollections.observableArrayList();

    private final ObservableList<Qualification> listeQualifications =
            FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        boolean admin = UserSession.getInstance().isAdmin();
        deleteButton.setVisible(admin);
        deleteButton.setManaged(admin);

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
        actifColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null
                        : (item ? I18n.get("common.yes") : I18n.get("common.no")));
            }
        });

        qualificationColumn.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleStringProperty(
                        String.valueOf(
                                cell.getValue().getIdQualification()
                        )
                )
        );

        FilteredList<Ouvrier> filtered = new FilteredList<>(listeOuvriers, item -> true);
        SortedList<Ouvrier> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(ouvrierTable.comparatorProperty());
        ouvrierTable.setItems(sorted);
        searchField.textProperty().addListener((obs, oldValue, newValue) -> {
            String query = newValue == null ? "" : newValue.trim().toLowerCase(Locale.ROOT);
            filtered.setPredicate(worker -> query.isEmpty() || String.join(" ",
                    worker.getNom(), worker.getPrenom(), worker.getCin(),
                    String.valueOf(worker.getTelephone()), String.valueOf(worker.getIdQualification()))
                    .toLowerCase(Locale.ROOT).contains(query));
        });
        TableContextMenuSupport.install(
                ouvrierTable,
                this::afficherDetailsOuvrier,
                ouvrier -> {
                    ouvrierTable.getSelectionModel().select(ouvrier);
                    selectionnerOuvrier();
                },
                ouvrier -> {
                    ouvrierTable.getSelectionModel().select(ouvrier);
                    supprimerOuvrier();
                },
                () -> true,
                () -> UserSession.getInstance().isAdmin(),
                I18n.get("ouvriers.menu.assign"),
                this::affectationRapide
        );

        chargerQualifications();

        filtreQualificationCombo.setItems(
                FXCollections.observableArrayList(listeQualifications)
        );

        afficherOuvriers();

        rechercheField.textProperty().addListener(
                (observable, ancienneValeur, nouvelleValeur) ->
                        appliquerRechercheMulticritere()
        );
    }

    private void chargerQualifications() {
        listeQualifications.clear();
        try {
            listeQualifications.setAll(ouvrierService.listerQualifications());
            qualificationCombo.setItems(listeQualifications);
        } catch (DatabaseException e) {
            afficherErreur(I18n.get("ouvriers.error.load_qual"), e);
        }
    }

    @FXML
    public void afficherOuvriers() {
        listeOuvriers.clear();
        try {
            listeOuvriers.addAll(ouvrierService.afficherTous());
        } catch (DatabaseException e) {
            afficherErreur(I18n.get("ouvriers.error.load"), e);
        }
    }

    private void appliquerRechercheMulticritere() {
        if (filtreQualificationCombo == null
                || disponiblesCheck == null
                || rechercheField == null) {
            return;
        }

        String recherche = rechercheField.getText();
        Qualification qualification = filtreQualificationCombo.getValue();
        int idQualification = (qualification == null) ? 0 : qualification.getIdQualification();
        boolean disponiblesSeulement = disponiblesCheck.isSelected();

        int idChantier = 0;
        double tauxPresenceMinimum = -1;

        String chantierTexte = filterChantierField.getText().trim();
        if (!chantierTexte.isEmpty()) {
            try {
                idChantier = Integer.parseInt(chantierTexte);
                if (idChantier <= 0) {
                    afficherMessage(I18n.get("ouvriers.error.site_id_positive"));
                    return;
                }
            } catch (NumberFormatException e) {
                afficherMessage(I18n.get("ouvriers.error.site_id_invalid"));
                return;
            }
        }

        String tauxTexte = filterTauxPresenceField.getText().trim();
        if (!tauxTexte.isEmpty()) {
            try {
                tauxPresenceMinimum = Double.parseDouble(tauxTexte.replace(",", "."));
                if (tauxPresenceMinimum < 0 || tauxPresenceMinimum > 100) {
                    afficherMessage(I18n.get("ouvriers.error.rate_range"));
                    return;
                }
            } catch (NumberFormatException e) {
                afficherMessage(I18n.get("ouvriers.error.rate_invalid"));
                return;
            }
        }

        try {
            listeOuvriers.setAll(ouvrierService.rechercherAvecFiltres(
                    recherche,
                    idQualification,
                    disponiblesSeulement,
                    idChantier,
                    tauxPresenceMinimum
            ));
        } catch (DatabaseException | IllegalArgumentException e) {
            afficherErreur(I18n.get("ouvriers.error.search"), e);
        }
    }

    @FXML
    public void ajouterOuvrier() {
        if (!champsValides()) {
            return;
        }

        Qualification qualification = qualificationCombo.getValue();

        Ouvrier ouvrier = new Ouvrier(
                0,
                nomField.getText().trim(),
                prenomField.getText().trim(),
                cinField.getText().trim(),
                telephoneField.getText().trim(),
                Double.parseDouble(salaireField.getText().trim().replace(",", ".")),
                qualification.getIdQualification(),
                actifCheck.isSelected()
        );

        try {
            if (ouvrierService.ajouter(ouvrier)) {
                ToastNotification.show(ouvrierTable, I18n.get("ouvriers.toast.added"));
                viderChamps();
                afficherOuvriers();
            }
        } catch (DatabaseException | IllegalArgumentException e) {
            afficherErreur(I18n.get("ouvriers.error.add"), e);
        }
    }

    @FXML
    public void modifierOuvrier() {
        Ouvrier selection = ouvrierTable.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherMessage(I18n.get("ouvriers.error.select"));
            return;
        }

        if (!champsValides()) {
            return;
        }

        Qualification qualification = qualificationCombo.getValue();

        selection.setNom(nomField.getText().trim());
        selection.setPrenom(prenomField.getText().trim());
        selection.setCin(cinField.getText().trim());
        selection.setTelephone(telephoneField.getText().trim());
        selection.setSalaireJour(Double.parseDouble(salaireField.getText().trim().replace(",", ".")));
        selection.setIdQualification(qualification.getIdQualification());
        selection.setActif(actifCheck.isSelected());

        try {
            if (ouvrierService.modifier(selection)) {
                ToastNotification.show(ouvrierTable, I18n.get("ouvriers.toast.updated"));
                viderChamps();
                afficherOuvriers();
            }
        } catch (DatabaseException | IllegalArgumentException e) {
            afficherErreur(I18n.get("ouvriers.error.update"), e);
        }
    }

    @FXML
    public void supprimerOuvrier() {
        if (!UserSession.getInstance().isAdmin()) {
            afficherErreur(I18n.get("ouvriers.error.delete_admin"),
                    new SecurityException(I18n.get("nav.access_denied.title")));
            return;
        }

        Ouvrier selection = ouvrierTable.getSelectionModel().getSelectedItem();
        if (selection == null) {
            afficherMessage(I18n.get("ouvriers.error.select"));
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle(I18n.get("common.confirmation"));
        confirmation.setHeaderText(I18n.format("ouvriers.delete.header",
                (selection.getPrenom() + " " + selection.getNom()).trim()));
        confirmation.setContentText(I18n.get("ouvriers.delete.content"));
        TableContextMenuSupport.styleDialog(confirmation);

        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                if (ouvrierService.supprimer(selection.getIdOuvrier())) {
                    ToastNotification.show(ouvrierTable, I18n.get("ouvriers.toast.deleted"));
                    viderChamps();
                    afficherOuvriers();
                }
            } catch (DatabaseException | SecurityException e) {
                afficherErreur(I18n.get("ouvriers.error.delete"), e);
            }
        }
    }

    @FXML
    public void selectionnerOuvrier() {
        Ouvrier selection = ouvrierTable.getSelectionModel().getSelectedItem();
        if (selection == null) {
            return;
        }

        nomField.setText(selection.getNom());
        prenomField.setText(selection.getPrenom());
        cinField.setText(selection.getCin());
        telephoneField.setText(selection.getTelephone());
        salaireField.setText(String.valueOf(selection.getSalaireJour()));
        actifCheck.setSelected(selection.isActif());

        for (Qualification q : listeQualifications) {
            if (q.getIdQualification() == selection.getIdQualification()) {
                qualificationCombo.setValue(q);
                break;
            }
        }
    }

    private void afficherDetailsOuvrier(Ouvrier ouvrier) {
        ToastNotification.show(ouvrierTable, I18n.format("ouvriers.details",
                (ouvrier.getPrenom() + " " + ouvrier.getNom()).trim(),
                ouvrier.getCin(),
                ouvrier.getTelephone(),
                ouvrier.getSalaireJour(),
                ouvrier.getIdQualification(),
                I18n.translateStatus(ouvrier.isActif() ? "Actif" : "Inactif")));
    }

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
        for (Control control : new Control[]{nomField, prenomField, cinField, telephoneField, salaireField, qualificationCombo}) {
            control.getStyleClass().remove("input-invalid");
        }
    }

    private boolean champsValides() {
        for (Control control : new Control[]{nomField, prenomField, cinField, telephoneField, salaireField, qualificationCombo}) {
            control.getStyleClass().remove("input-invalid");
        }
        TextField[] required = {nomField, prenomField, cinField, telephoneField, salaireField};
        for (TextField field : required) {
            if (field.getText() == null || field.getText().isBlank()) {
                validationError(field, I18n.get("ouvriers.error.required"));
                return false;
            }
        }
        if (qualificationCombo.getValue() == null) {
            validationError(qualificationCombo, I18n.get("ouvriers.error.qualification_required"));
            return false;
        }

        try {
            double salaire = Double.parseDouble(salaireField.getText().trim().replace(",", "."));
            if (salaire < 0) {
                validationError(salaireField, I18n.get("ouvriers.error.salary_positive"));
                return false;
            }
        } catch (NumberFormatException e) {
            validationError(salaireField, I18n.get("ouvriers.error.salary_invalid"));
            return false;
        }

        return true;
    }

    private void validationError(Control control, String message) {
        control.getStyleClass().add("input-invalid");
        control.requestFocus();
        afficherErreur(I18n.get("ouvriers.error.invalid_title"), new IllegalArgumentException(message));
    }

    @FXML
    public void appliquerFiltres() {
        appliquerRechercheMulticritere();
    }

    @FXML
    public void reinitialiserFiltres() {
        filtreQualificationCombo.getSelectionModel().clearSelection();
        disponiblesCheck.setSelected(false);
        rechercheField.clear();
        filterChantierField.clear();
        filterTauxPresenceField.clear();
        appliquerRechercheMulticritere();
    }

    private void affectationRapide(Ouvrier ouvrier) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle(I18n.get("ouvriers.assign.title"));
        dialog.setHeaderText(I18n.format("ouvriers.assign.header",
                (ouvrier.getNom() + " " + ouvrier.getPrenom()).trim()));
        dialog.setContentText(I18n.get("ouvriers.assign.prompt"));
        TableContextMenuSupport.styleDialog(dialog);

        dialog.showAndWait().ifPresent(texte -> {
            try {
                int idChantier = Integer.parseInt(texte.trim());
                if (idChantier <= 0) {
                    afficherMessage(I18n.get("ouvriers.assign.positive"));
                    return;
                }

                boolean resultat = affectationService.affecterOuvrier(
                        ouvrier.getIdOuvrier(),
                        idChantier
                );
                if (resultat) {
                    ToastNotification.show(ouvrierTable, I18n.get("ouvriers.assign.success"));
                } else {
                    afficherMessage(I18n.get("ouvriers.assign.exists"));
                }
                appliquerRechercheMulticritere();

            } catch (NumberFormatException e) {
                afficherErreur(I18n.get("ouvriers.assign.invalid_title"),
                        new IllegalArgumentException(I18n.get("ouvriers.assign.invalid_id"), e));
            } catch (DatabaseException | IllegalArgumentException e) {
                afficherErreur(I18n.get("ouvriers.assign.error"), e);
            }
        });
    }

    private void afficherMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(I18n.get("common.info"));
        alert.setHeaderText(null);
        alert.setContentText(message);
        TableContextMenuSupport.styleDialog(alert);
        alert.showAndWait();
    }

    private void afficherErreur(String message, Exception e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(I18n.get("common.error"));
        alert.setHeaderText(message);
        alert.setContentText(e.getMessage());
        TableContextMenuSupport.styleDialog(alert);
        alert.showAndWait();
    }
}
