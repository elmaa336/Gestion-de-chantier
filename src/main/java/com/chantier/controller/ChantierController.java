package com.chantier.controller;

import com.chantier.model.Chantier;
import com.chantier.model.filtre.CriteresFiltrageChantier;
import com.chantier.service.ChantierService;
import com.chantier.service.FiltresMetier;
import com.chantier.service.PhaseService;
import com.chantier.service.TacheService;
import com.chantier.util.BusEvenementsDonnees;
import com.chantier.util.DatabaseException;
import com.chantier.util.UserSession;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;
import com.chantier.view.dialogs.DialogueConfirmationSuppression;
import com.chantier.view.dialogs.DialogueFicheChantier;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.layout.HBox;
import javafx.geometry.Pos;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

public class ChantierController {

    @FXML private Label totalCountLabel;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> etatFilterBox;
    // Itération 3 (évolution 2) : filtres multicritères additionnels.
    @FXML private DatePicker dateDebutFiltrePicker;
    @FXML private DatePicker dateFinFiltrePicker;
    @FXML private Spinner<Integer> avancementMinSpinner;
    @FXML private Spinner<Integer> avancementMaxSpinner;
    @FXML private Label uniteAvancementLabel;

    @FXML private TableView<Chantier> chantierTable;
    @FXML private Button phaseTachesButton;
    @FXML private TableColumn<Chantier, String> nomCol;
    @FXML private TableColumn<Chantier, String> clientCol;
    @FXML private TableColumn<Chantier, String> adresseCol;
    @FXML private TableColumn<Chantier, String> budgetCol;
    @FXML private TableColumn<Chantier, String> dateDebutCol;
    @FXML private TableColumn<Chantier, String> dateFinCol;
    @FXML private TableColumn<Chantier, String> etatCol;
    @FXML private TableColumn<Chantier, Integer> avancementCol;

    @FXML private Label formModeLabel;
    @FXML private TextField nomField;
    @FXML private TextField clientField;
    @FXML private TextField adresseField;
    @FXML private TextField budgetField;
    @FXML private DatePicker dateDebutPicker;
    @FXML private DatePicker dateFinPicker;
    @FXML private ComboBox<String> etatBox;

    @FXML private Button saveButton;
    @FXML private Button deleteButton;
    @FXML private Label statusLabel;

    private final ChantierService chantierService = new ChantierService();
    private final PhaseService phaseService = new PhaseService();
    private final TacheService tacheService = new TacheService();
    private final ObservableList<Chantier> chantiers = FXCollections.observableArrayList();
    private FilteredList<Chantier> filteredChantiers;
    private Chantier selectedChantier;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML
    private void initialize() {
        etatBox.setItems(FXCollections.observableArrayList("En cours", "Planifié", "Suspendu", "Terminé", "Annulé"));
        etatBox.setValue("En cours");

        etatFilterBox.setItems(FXCollections.observableArrayList("Tous", "En cours", "Planifié", "Suspendu", "Terminé", "Annulé"));
        etatFilterBox.setValue("Tous");

        javafx.util.StringConverter<LocalDate> dateConverter = new javafx.util.StringConverter<>() {
            @Override public String toString(LocalDate date) { return date == null ? "" : date.format(DATE_FMT); }
            @Override public LocalDate fromString(String text) { return text == null || text.isBlank() ? null : LocalDate.parse(text, DATE_FMT); }
        };
        dateDebutPicker.setConverter(dateConverter);
        dateFinPicker.setConverter(dateConverter);
        boolean admin = UserSession.getInstance().isAdmin();
        deleteButton.setVisible(admin);
        deleteButton.setManaged(admin);
        // Itération 3 : convertisseur commun aux pickers de filtre.
        dateDebutFiltrePicker.setConverter(dateConverter);
        dateFinFiltrePicker.setConverter(dateConverter);

        // Itération 3 : spinners de seuil d'avancement (0 à 100 %, neutre par défaut).
        avancementMinSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 100, 0, 5));
        avancementMinSpinner.setEditable(true);
        avancementMinSpinner.valueProperty().addListener((obs, o, n) -> applyFilter());
        avancementMaxSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 100, 100, 5));
        avancementMaxSpinner.setEditable(true);
        avancementMaxSpinner.valueProperty().addListener((obs, o, n) -> applyFilter());
        // Unité « % » : définie en code car la syntaxe FXML interprète toute
        // valeur d'attribut préfixée par % comme une clé de ressource.
        uniteAvancementLabel.setText("%");
        dateDebutFiltrePicker.valueProperty().addListener((obs, o, n) -> applyFilter());
        dateFinFiltrePicker.valueProperty().addListener((obs, o, n) -> applyFilter());
        phaseTachesButton.setOnAction(event -> ouvrirPhasesTaches());
        setupTable();
        refreshChantiers();
    }

    @FXML
    private void ouvrirPhasesTaches() {
        Chantier selection = chantierTable.getSelectionModel().getSelectedItem();
        if (selection == null) {
            selection = selectedChantier;
        }
        if (selection == null) {
            afficherAlerte(
                    Alert.AlertType.INFORMATION,
                    "Sélectionnez d'abord un chantier dans la liste."
            );
            return;
        }

        try {
            new PhaseTacheController().ouvrir(
                    selection,
                    chantierTable.getScene().getWindow()
            );
            refreshChantiers();
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            afficherAlerte(
                    Alert.AlertType.ERROR,
                    "Impossible d'ouvrir les phases et tâches : "
                            + Optional.ofNullable(exception.getMessage())
                                    .orElse(exception.getClass().getSimpleName())
            );
        }
    }

    private void afficherAlerte(Alert.AlertType type, String message) {
        if (type == Alert.AlertType.INFORMATION) {
            ToastNotification.show(chantierTable, message);
            return;
        }
        Alert alert = new Alert(type, message);
        alert.setTitle(type == Alert.AlertType.ERROR ? "Erreur" : "Phases et tâches");
        alert.setHeaderText(type == Alert.AlertType.ERROR
                ? "Ouverture des phases impossible"
                : "Aucun chantier sélectionné");
        if (chantierTable.getScene() != null) {
            alert.initOwner(chantierTable.getScene().getWindow());
        }
        TableContextMenuSupport.styleDialog(alert);
        alert.showAndWait();
    }

    private void setupTable() {
        chantierTable.setPlaceholder(new Label("Aucun chantier enregistré."));
        chantierTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        chantierTable.setFixedCellSize(40);

        nomCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNom()));
        clientCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getClient() != null ? c.getValue().getClient() : "—"
        ));
        adresseCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getAdresse() != null ? c.getValue().getAdresse() : "—"
        ));
        budgetCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getBudgetPrevisionnel() != null
                        ? String.format(Locale.US, "%.2f", c.getValue().getBudgetPrevisionnel())
                        : "0.00"
        ));
        dateDebutCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getDateDebut() != null ? c.getValue().getDateDebut().format(DATE_FMT) : "—"
        ));
        dateFinCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getDateFinPrevue() != null ? c.getValue().getDateFinPrevue().format(DATE_FMT) : "—"
        ));
        etatCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getEtat()));

        avancementCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getAvancement()));
        avancementCol.setCellFactory(col -> new TableCell<>() {
            private final ProgressBar bar = new ProgressBar();
            private final Label pourcentage = new Label();
            private final HBox contenu = new HBox(7, bar, pourcentage);
            {
                bar.setPrefWidth(82);
                contenu.setAlignment(Pos.CENTER_LEFT);
            }
            @Override protected void updateItem(Integer avancement, boolean empty) {
                super.updateItem(avancement, empty);
                if (empty || avancement == null) { setGraphic(null); }
                else { bar.setProgress(avancement / 100.0); pourcentage.setText(avancement + " %"); setGraphic(contenu); }
            }
        });

        etatCol.setCellFactory(col -> new TableCell<>() {
            private final Label pill = new Label();

            @Override
            protected void updateItem(String etat, boolean empty) {
                super.updateItem(etat, empty);
                if (empty || etat == null) {
                    setGraphic(null);
                } else {
                    pill.setText(etat);
                    pill.getStyleClass().setAll(
                            "status-pill",
                            ("En cours".equals(etat) || "Terminé".equals(etat)) ? "status-active" : "status-inactive"
                    );
                    setGraphic(pill);
                }
            }
        });

        filteredChantiers = new FilteredList<>(chantiers, c -> true);
        SortedList<Chantier> sorted = new SortedList<>(filteredChantiers);
        sorted.comparatorProperty().bind(chantierTable.comparatorProperty());
        chantierTable.setItems(sorted);

        searchField.textProperty().addListener((obs, oldV, newV) -> applyFilter());
        etatFilterBox.valueProperty().addListener((obs, oldV, newV) -> applyFilter());

        chantierTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                populateForm(newV);
            }
        });
        TableContextMenuSupport.install(
                chantierTable,
                this::afficherFicheChantier,
                this::populateForm,
                chantier -> {
                    selectedChantier = chantier;
                    handleDelete();
                },
                () -> true,
                () -> UserSession.getInstance().isAdmin()
        );
    }

    /** Ouvre la fiche détaillée en lecture seule du chantier (action « Consulter la fiche »). */
    private void afficherFicheChantier(Chantier chantier) {
        DialogueFicheChantier.afficher(chantier);
    }

    /**
     * Recalcule le filtre combiné à partir de tous les contrôles disponibles.
     * La logique de prédicats est déléguée à {@link FiltresMetier} (testable).
     */
    private void applyFilter() {
        CriteresFiltrageChantier criteres = new CriteresFiltrageChantier(
                searchField.getText(),
                etatFilterBox.getValue(),
                dateDebutFiltrePicker.getValue(),
                dateFinFiltrePicker.getValue(),
                avancementMinSpinner.getValue(),
                avancementMaxSpinner.getValue()
        );
        filteredChantiers.setPredicate(FiltresMetier.predicatChantier(criteres));
        mettreAJourCompteur();
    }

    /** Remet tous les contrôles de filtre à leur état neutre. */
    @FXML
    private void handleResetFiltres() {
        searchField.clear();
        etatFilterBox.setValue("Tous");
        dateDebutFiltrePicker.setValue(null);
        dateFinFiltrePicker.setValue(null);
        avancementMinSpinner.getValueFactory().setValue(0);
        avancementMaxSpinner.getValueFactory().setValue(100);
    }

    /** Affiche « X sur Y chantiers » et signale visuellement un filtre actif. */
    private void mettreAJourCompteur() {
        int affiches = filteredChantiers.size();
        int total = chantiers.size();
        if (affiches == total) {
            totalCountLabel.setText(affiches + (affiches == 1 ? " chantier" : " chantiers"));
        } else {
            totalCountLabel.setText(affiches + " sur " + total
                    + (total == 1 ? " chantier" : " chantiers"));
        }
    }

    private void refreshChantiers() {
        try {
            chantiers.setAll(chantierService.listerTous());
            applyFilter();
        } catch (DatabaseException e) {
            setFeedback("Erreur chargement chantiers : " + e.getMessage(), false);
        }
    }

    @FXML
    private void handleSave() {
        if (!validateForm()) {
            return;
        }

        BigDecimal budget = BigDecimal.ZERO;
        if (!budgetField.getText().isBlank()) {
            try {
                budget = new BigDecimal(budgetField.getText().trim().replace(",", "."));
                if (budget.compareTo(BigDecimal.ZERO) < 0) {
                    setFeedback("Le budget ne peut pas être négatif.", false);
                    markInvalid(budgetField);
                    budgetField.requestFocus();
                    return;
                }
            } catch (NumberFormatException e) {
                setFeedback("Budget invalide (ex : 150000.00).", false);
                markInvalid(budgetField);
                budgetField.requestFocus();
                return;
            }
        }

        LocalDate debut = dateDebutPicker.getValue();
        LocalDate fin = dateFinPicker.getValue();
        if (debut != null && fin != null && fin.isBefore(debut)) {
            setFeedback("La date de fin prévue doit être après la date de début.", false);
            markInvalid(dateFinPicker);
            dateFinPicker.requestFocus();
            return;
        }

        boolean creating = (selectedChantier == null);
        Chantier chantier = new Chantier(
                nomField.getText().trim(),
                clientField.getText().trim(),
                adresseField.getText().trim(),
                budget,
                etatBox.getValue(),
                debut,
                fin,
                creating ? null : selectedChantier.getIdChef(),
                creating ? null : selectedChantier.getIdConducteur()
        );

        try {
            if (creating) {
                chantierService.ajouter(chantier);
                refreshChantiers();
                handleClearForm();
                setFeedback("Chantier ajouté avec succès.", true);
                // Itération 3 : notifie le bus pour le rafraîchissement temps réel du tableau de bord.
                BusEvenementsDonnees.getInstance().notifier(BusEvenementsDonnees.TypeEvenement.CHANTIER);
            } else {
                chantier.setIdChantier(selectedChantier.getIdChantier());
                if (chantierService.modifier(chantier)) {
                    refreshChantiers();
                    handleClearForm();
                    setFeedback("Chantier modifié avec succès.", true);
                    BusEvenementsDonnees.getInstance().notifier(BusEvenementsDonnees.TypeEvenement.CHANTIER);
                } else {
                    setFeedback("Aucune modification effectuée.", false);
                }
            }
        } catch (DatabaseException | IllegalArgumentException e) {
            setFeedback("Erreur base de données : " + e.getMessage(), false);
        }
    }

    @FXML
    private void handleDelete() {
        if (!UserSession.getInstance().isAdmin()) {
            setFeedback("La suppression des chantiers est réservée aux administrateurs.", false);
            return;
        }
        if (selectedChantier == null) {
            setFeedback("Sélectionnez un chantier à supprimer.", false);
            return;
        }
        supprimerChantier(selectedChantier);
    }

    /** Supprime le chantier fourni après confirmation structurée (clic droit inclus). */
    private void supprimerChantier(Chantier cible) {
        if (cible == null) {
            setFeedback("Sélectionnez un chantier à supprimer.", false);
            return;
        }

        int phases;
        int taches;
        try {
            phases = phaseService.compterParChantier(cible.getIdChantier());
            taches = tacheService.compterParChantier(cible.getIdChantier());
        } catch (DatabaseException e) {
            setFeedback("Impossible de vérifier les éléments liés : " + e.getMessage(), false);
            return;
        }

        Optional<ButtonType> result = DialogueConfirmationSuppression
                .pourSuppressionChantier(cible, phases, taches);
        if (!DialogueConfirmationSuppression.estConfirmee(result)) {
            return;
        }

        try {
            if (chantierService.supprimer(cible.getIdChantier())) {
                if (cible == selectedChantier) {
                    selectedChantier = null;
                }
                refreshChantiers();
                handleClearForm();
                setFeedback("Chantier supprimé.", true);
                // Itération 3 : la suppression en cascade modifie aussi les statistiques.
                BusEvenementsDonnees.getInstance().notifier(BusEvenementsDonnees.TypeEvenement.CHANTIER);
            } else {
                setFeedback("Suppression impossible.", false);
            }
        } catch (DatabaseException | IllegalArgumentException | SecurityException e) {
            setFeedback("Erreur suppression : " + e.getMessage(), false);
        }
    }

    private boolean validateForm() {
        clearInvalidFields();
        if (nomField.getText() == null || nomField.getText().isBlank()) {
            validationError(nomField, "Le nom du chantier est obligatoire.");
            return false;
        }
        return true;
    }

    private void populateForm(Chantier c) {
        selectedChantier = c;
        formModeLabel.setText("Modifier le chantier");
        saveButton.setText("Enregistrer");
        deleteButton.setDisable(false);

        nomField.setText(c.getNom());
        clientField.setText(c.getClient() != null ? c.getClient() : "");
        adresseField.setText(c.getAdresse() != null ? c.getAdresse() : "");
        budgetField.setText(c.getBudgetPrevisionnel() != null ? c.getBudgetPrevisionnel().toPlainString() : "");
        dateDebutPicker.setValue(c.getDateDebut());
        dateFinPicker.setValue(c.getDateFinPrevue());
        etatBox.setValue(c.getEtat() != null ? c.getEtat() : "En cours");

        setFeedback("", false);
    }

    @FXML
    private void handleClearForm() {
        selectedChantier = null;
        if (chantierTable != null) {
            chantierTable.getSelectionModel().clearSelection();
        }
        nomField.clear();
        clientField.clear();
        adresseField.clear();
        budgetField.clear();
        dateDebutPicker.setValue(null);
        dateFinPicker.setValue(null);
        etatBox.setValue("En cours");

        formModeLabel.setText("Nouveau chantier");
        saveButton.setText("Créer");
        deleteButton.setDisable(true);
        setFeedback("", false);
    }

    private void setFeedback(String message, boolean success) {
        if (statusLabel == null) return;
        statusLabel.setText(message);
        statusLabel.getStyleClass().removeAll("feedback-success", "feedback-danger", "feedback-info");
        if (!message.isEmpty()) {
            statusLabel.getStyleClass().add(success ? "feedback-success" : "feedback-danger");
            if (success) ToastNotification.show(statusLabel, message);
        }
    }

    private void validationError(javafx.scene.control.Control control, String message) {
        markInvalid(control);
        control.requestFocus();
        setFeedback(message, false);
    }

    private void markInvalid(javafx.scene.control.Control control) {
        if (!control.getStyleClass().contains("input-invalid")) control.getStyleClass().add("input-invalid");
    }

    private void clearInvalidFields() {
        for (javafx.scene.control.Control control : new javafx.scene.control.Control[]{
                nomField, clientField, adresseField, budgetField, dateDebutPicker, dateFinPicker, etatBox}) {
            control.getStyleClass().remove("input-invalid");
        }
    }
}
