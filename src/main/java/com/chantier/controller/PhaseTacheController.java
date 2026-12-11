package com.chantier.controller;

import com.chantier.model.Chantier;
import com.chantier.model.Ouvrier;
import com.chantier.model.Phase;
import com.chantier.model.Tache;
import com.chantier.model.TacheHistorique;
import com.chantier.model.filtre.CriteresFiltrageTache;
import com.chantier.service.FiltresMetier;
import com.chantier.service.OuvrierService;
import com.chantier.service.PhaseService;
import com.chantier.service.TacheHistoriqueService;
import com.chantier.service.TacheService;
import com.chantier.util.AppPreferences;
import com.chantier.util.BusEvenementsDonnees;
import com.chantier.util.DatabaseException;
import com.chantier.util.I18n;
import com.chantier.util.UserSession;
import com.chantier.view.TableContextMenuSupport;
import com.chantier.view.ToastNotification;
import com.chantier.view.dialogs.DialogueConfirmationSuppression;
import com.chantier.view.dialogs.DialogueFicheTache;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Spinner;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class PhaseTacheController {
    private static final DateTimeFormatter HISTORIQUE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final PhaseService phaseService = new PhaseService();
    private final TacheService tacheService = new TacheService();
    private final TacheHistoriqueService historiqueService = new TacheHistoriqueService();
    private final OuvrierService ouvrierService = new OuvrierService();

    private final ObservableList<Phase> phases = FXCollections.observableArrayList();
    private final ObservableList<Tache> taches = FXCollections.observableArrayList();
    private final FilteredList<Tache> tachesFiltrees = new FilteredList<>(taches, tache -> true);
    private final ObservableList<Ouvrier> ouvriers = FXCollections.observableArrayList();
    private final ObservableList<TacheHistorique> historique = FXCollections.observableArrayList();

    private final TextField filtreTitreField = new TextField();
    private final ComboBox<String> filtreStatutBox = new ComboBox<>();
    private final DatePicker filtreDebutPicker = new DatePicker();
    private final DatePicker filtreFinPicker = new DatePicker();
    private final Spinner<Integer> filtreAvancementMinSpinner = new Spinner<>(0, 100, 0, 5);
    private final Spinner<Integer> filtreAvancementMaxSpinner = new Spinner<>(0, 100, 100, 5);
    private final Label filtreCompteurLabel = new Label();

    private final TableView<Phase> phaseTable = new TableView<>();
    private final TableView<Tache> tacheTable = new TableView<>();
    private final ListView<TacheHistorique> historiqueList = new ListView<>();
    private final TextField titreField = new TextField();
    private final TextField responsableField = new TextField();
    private final ContextMenu suggestionsOuvriers = new ContextMenu();
    private final DatePicker debutPicker = new DatePicker();
    private final DatePicker finPicker = new DatePicker();
    private final Spinner<Integer> avancementSpinner = new Spinner<>(0, 100, 0);
    private final Label progressionLabel = new Label();
    private final Label messageLabel = new Label();

    private Chantier chantier;
    private Phase phaseSelectionnee;
    private Tache tacheSelectionnee;
    private Ouvrier responsableSelectionne;
    private boolean selectionSuggestionEnCours;

    public void ouvrir(Chantier chantier, Window owner) {
        this.chantier = chantier;
        progressionLabel.setText(I18n.format("phases.progress", 0));

        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(I18n.format("phases.window.title", chantier.getNom()));
        stage.setMinWidth(1050);
        stage.setMinHeight(700);
        Scene scene = new Scene(construireVue(), 1180, 760);
        AppPreferences.applyTo(scene);
        stage.setScene(scene);

        charger();
        stage.showAndWait();
    }

    private BorderPane construireVue() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("phase-task-root");
        root.setPadding(new Insets(18));

        Label titre = new Label(I18n.format("phases.header.title", chantier.getNom()));
        titre.getStyleClass().add("phase-task-title");
        Button fermer = new Button(I18n.get("common.close"));
        fermer.getStyleClass().add("btn-secondary");
        fermer.setOnAction(event -> ((Stage) root.getScene().getWindow()).close());

        HBox haut = new HBox(14, titre, progressionLabel, fermer);
        haut.setAlignment(Pos.CENTER_LEFT);
        haut.setPadding(new Insets(0, 0, 14, 0));
        root.setTop(haut);

        construireTablePhases();
        construireTableTaches();
        chargerOuvriers();
        configurerRechercheOuvrier();

        Button ajouterPhase = new Button(I18n.get("phases.btn.add_phase"));
        Button supprimerPhase = new Button(I18n.get("phases.btn.delete_phase"));
        ajouterPhase.getStyleClass().add("btn-primary");
        supprimerPhase.getStyleClass().add("btn-danger-ghost");
        boolean admin = UserSession.getInstance().isAdmin();
        supprimerPhase.setVisible(admin);
        supprimerPhase.setManaged(admin);
        ajouterPhase.setOnAction(event -> ajouterPhase());
        supprimerPhase.setOnAction(event -> supprimerPhase());

        VBox panneauPhases = new VBox(
                10,
                new Label(I18n.get("phases.section.phases")),
                phaseTable,
                new HBox(8, ajouterPhase, supprimerPhase)
        );
        panneauPhases.getStyleClass().add("panel");
        panneauPhases.setPadding(new Insets(12));
        panneauPhases.setPrefWidth(310);

        responsableField.setPromptText(I18n.get("phases.form.assignee_prompt"));
        finPicker.setPromptText(I18n.get("phases.form.end_prompt"));
        debutPicker.setPromptText(I18n.get("phases.form.start_prompt"));
        avancementSpinner.setEditable(true);

        GridPane formulaire = new GridPane();
        formulaire.setHgap(8);
        formulaire.setVgap(8);
        formulaire.add(new Label(I18n.get("phases.form.task")), 0, 0);
        formulaire.add(titreField, 1, 0);
        formulaire.add(new Label(I18n.get("phases.form.assignee")), 0, 1);
        formulaire.add(responsableField, 1, 1);
        formulaire.add(new Label(I18n.get("phases.form.start")), 0, 2);
        formulaire.add(debutPicker, 1, 2);
        formulaire.add(new Label(I18n.get("phases.form.end")), 0, 3);
        formulaire.add(finPicker, 1, 3);
        formulaire.add(new Label(I18n.get("phases.form.progress")), 0, 4);
        formulaire.add(avancementSpinner, 1, 4);

        Button enregistrer = new Button(I18n.get("phases.btn.save_task"));
        Button nouvelle = new Button(I18n.get("phases.btn.new_task"));
        Button supprimer = new Button(I18n.get("common.delete"));
        enregistrer.getStyleClass().add("btn-primary");
        nouvelle.getStyleClass().add("btn-secondary");
        supprimer.getStyleClass().add("btn-danger-ghost");
        supprimer.setVisible(admin);
        supprimer.setManaged(admin);
        enregistrer.setOnAction(event -> enregistrerTache());
        nouvelle.setOnAction(event -> viderFormulaire());
        supprimer.setOnAction(event -> supprimerTache());

        HBox actions = new HBox(8, enregistrer, nouvelle, supprimer);
        historiqueList.setPrefHeight(110);
        historiqueList.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(TacheHistorique entree, boolean empty) {
                super.updateItem(entree, empty);
                if (empty || entree == null) {
                    setText(null);
                    return;
                }

                String date = entree.getDateModification() == null
                        ? ""
                        : HISTORIQUE_FORMAT.format(entree.getDateModification());
                String auteur = Optional.ofNullable(entree.getNomUtilisateur())
                        .orElse(I18n.get("phases.user_deleted"));
                String commentaire = entree.getCommentaire() == null
                        || entree.getCommentaire().isBlank()
                        ? ""
                        : " — " + entree.getCommentaire();

                setText(date + " — " + auteur + " : "
                        + entree.getAvancementAvant() + " % → "
                        + entree.getAvancementApres() + " %" + commentaire);
            }
        });

        VBox detail = new VBox(
                10,
                new Label(I18n.get("phases.section.tasks")),
                construireBarreFiltresTaches(),
                tacheTable,
                new Label(I18n.get("phases.section.task_detail")),
                formulaire,
                actions,
                new Label(I18n.get("phases.section.history")),
                historiqueList,
                messageLabel
        );
        detail.getStyleClass().add("panel");
        detail.setPadding(new Insets(12));

        SplitPane split = new SplitPane(panneauPhases, detail);
        split.setDividerPositions(0.28);
        root.setCenter(split);
        return root;
    }

    private HBox construireBarreFiltresTaches() {
        filtreTitreField.setPromptText(I18n.get("phases.filter.search"));
        filtreTitreField.setPrefColumnCount(14);
        filtreTitreField.textProperty().addListener((obs, o, n) -> appliquerFiltreTaches());

        I18n.configureStatusCombo(filtreStatutBox);
        filtreStatutBox.getItems().setAll(
                "Tous", "A faire", "En cours", "Terminée", "En retard");
        filtreStatutBox.setValue("Tous");
        filtreStatutBox.valueProperty().addListener((obs, o, n) -> appliquerFiltreTaches());

        filtreDebutPicker.setPromptText(I18n.get("common.from"));
        filtreFinPicker.setPromptText(I18n.get("common.to"));
        filtreDebutPicker.valueProperty().addListener((obs, o, n) -> appliquerFiltreTaches());
        filtreFinPicker.valueProperty().addListener((obs, o, n) -> appliquerFiltreTaches());

        filtreAvancementMinSpinner.setEditable(true);
        filtreAvancementMaxSpinner.setEditable(true);
        filtreAvancementMinSpinner.valueProperty().addListener((obs, o, n) -> appliquerFiltreTaches());
        filtreAvancementMaxSpinner.valueProperty().addListener((obs, o, n) -> appliquerFiltreTaches());

        Button reinitialiser = new Button(I18n.get("common.reset"));
        reinitialiser.getStyleClass().add("btn-secondary");
        reinitialiser.setOnAction(event -> reinitialiserFiltresTaches());

        filtreCompteurLabel.getStyleClass().add("filter-counter-label");

        HBox barre = new HBox(6,
                filtreTitreField, filtreStatutBox,
                filtreDebutPicker, filtreFinPicker,
                new Label(I18n.get("phases.filter.min")), filtreAvancementMinSpinner,
                new Label(I18n.get("phases.filter.max")), filtreAvancementMaxSpinner,
                reinitialiser, filtreCompteurLabel);
        barre.setAlignment(Pos.CENTER_LEFT);
        return barre;
    }

    private void appliquerFiltreTaches() {
        CriteresFiltrageTache criteres = new CriteresFiltrageTache(
                filtreTitreField.getText(),
                filtreStatutBox.getValue(),
                filtreDebutPicker.getValue(),
                filtreFinPicker.getValue(),
                filtreAvancementMinSpinner.getValue(),
                filtreAvancementMaxSpinner.getValue());
        tachesFiltrees.setPredicate(FiltresMetier.predicatTache(criteres));
        filtreCompteurLabel.setText(I18n.format("phases.filter.count", tachesFiltrees.size(), taches.size()));
    }

    private void reinitialiserFiltresTaches() {
        filtreTitreField.clear();
        filtreStatutBox.setValue("Tous");
        filtreDebutPicker.setValue(null);
        filtreFinPicker.setValue(null);
        filtreAvancementMinSpinner.getValueFactory().setValue(0);
        filtreAvancementMaxSpinner.getValueFactory().setValue(100);
    }

    private void construireTablePhases() {
        phaseTable.getStyleClass().add("data-table");
        phaseTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        phaseTable.getColumns().add(colPhase(I18n.get("phases.col.order"), phase -> Integer.toString(phase.getOrdre())));
        phaseTable.getColumns().add(colPhase(I18n.get("phases.col.phase"), Phase::getNom));
        phaseTable.getColumns().add(colPhase(I18n.get("phases.col.status"), phase -> I18n.translateStatus(phase.getEtat())));
        phaseTable.getColumns().add(colPhase(
                I18n.get("phases.col.progress"),
                phase -> phase.calculerAvancement() + " %"
        ));
        phaseTable.setItems(phases);
        phaseTable.getSelectionModel().selectedItemProperty().addListener((observable, oldPhase, newPhase) -> {
            phaseSelectionnee = newPhase;
            tacheSelectionnee = null;
            chargerTaches();
            viderFormulaire();
        });
        TableContextMenuSupport.install(
                phaseTable,
                this::afficherDetailsPhase,
                this::modifierPhase,
                phase -> {
                    phaseTable.getSelectionModel().select(phase);
                    supprimerPhase();
                },
                () -> true,
                () -> UserSession.getInstance().isAdmin()
        );
    }

    private void construireTableTaches() {
        tacheTable.getStyleClass().add("data-table");
        TableColumn<Tache, String> titreCol = new TableColumn<>(I18n.get("phases.col.task"));
        titreCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getTitre()));

        TableColumn<Tache, String> responsableCol = new TableColumn<>(I18n.get("phases.col.assignee"));
        responsableCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(Optional.ofNullable(
                        cell.getValue().getNomResponsable()
                ).orElse(I18n.get("phases.task.unassigned"))));

        TableColumn<Tache, String> avancementCol = new TableColumn<>(I18n.get("phases.col.progress"));
        avancementCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getAvancement() + " %"));

        TableColumn<Tache, String> etatCol = new TableColumn<>(I18n.get("phases.col.status"));
        etatCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(I18n.translateStatus(
                        cell.getValue().estEnRetard()
                                ? "En retard"
                                : cell.getValue().getStatut()
                )));

        tacheTable.getColumns().addAll(List.of(titreCol, responsableCol, avancementCol, etatCol));
        tacheTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tacheTable.setItems(tachesFiltrees);
        tacheTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldTache, newTache) -> {
                    tacheSelectionnee = newTache;
                    if (newTache != null) {
                        remplirFormulaire(newTache);
                    }
                }
        );
        TableContextMenuSupport.install(
                tacheTable,
                this::afficherFicheTache,
                tache -> {
                    tacheTable.getSelectionModel().select(tache);
                    remplirFormulaire(tache);
                },
                tache -> {
                    tacheTable.getSelectionModel().select(tache);
                    supprimerTache();
                },
                () -> true,
                () -> UserSession.getInstance().isAdmin(),
                I18n.get("phases.menu.history"),
                this::afficherHistoriqueTache
        );
    }

    private void afficherFicheTache(Tache tache) {
        try {
            DialogueFicheTache.afficher(
                    tache,
                    historiqueService.listerParTache(tache.getIdTache()));
        } catch (DatabaseException exception) {
            alerte(I18n.format("phases.error.history", exception.getMessage()));
        }
    }

    private void afficherHistoriqueTache(Tache tache) {
        tacheTable.getSelectionModel().select(tache);
        chargerHistorique();
    }

    private TableColumn<Phase, String> colPhase(
            String nom,
            java.util.function.Function<Phase, String> valeur
    ) {
        TableColumn<Phase, String> colonne = new TableColumn<>(nom);
        colonne.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(valeur.apply(cell.getValue())));
        return colonne;
    }

    private void chargerOuvriers() {
        try {
            ouvriers.setAll(ouvrierService.afficherTous());
        } catch (DatabaseException exception) {
            alerte(I18n.format("phases.error.load_workers", exception.getMessage()));
        }
    }

    private void configurerRechercheOuvrier() {
        responsableField.textProperty().addListener((observable, ancienTexte, texte) -> {
            if (selectionSuggestionEnCours) {
                return;
            }
            responsableSelectionne = null;
            afficherSuggestionsOuvriers(texte);
        });

        responsableField.setOnAction(event -> choisirPremiereSuggestion());
    }

    private void afficherSuggestionsOuvriers(String texte) {
        suggestionsOuvriers.hide();
        suggestionsOuvriers.getItems().clear();

        if (texte == null || texte.isBlank()) {
            return;
        }

        String recherche = texte.trim().toLowerCase(Locale.ROOT);
        List<Ouvrier> correspondances = ouvriers.stream()
                .filter(Ouvrier::isActif)
                .filter(ouvrier -> nomComplet(ouvrier).toLowerCase(Locale.ROOT).contains(recherche))
                .limit(8)
                .toList();

        if (correspondances.isEmpty()) {
            MenuItem aucuneCorrespondance = new MenuItem(I18n.get("phases.no_worker"));
            aucuneCorrespondance.setDisable(true);
            suggestionsOuvriers.getItems().add(aucuneCorrespondance);
        } else {
            for (Ouvrier ouvrier : correspondances) {
                MenuItem suggestion = new MenuItem(nomComplet(ouvrier));
                suggestion.setOnAction(event -> selectionnerOuvrier(ouvrier));
                suggestionsOuvriers.getItems().add(suggestion);
            }
        }

        if (responsableField.isFocused()) {
            AppPreferences.applyTo(suggestionsOuvriers);
            suggestionsOuvriers.show(responsableField, Side.BOTTOM, 0, 0);
        }
    }

    private void choisirPremiereSuggestion() {
        if (suggestionsOuvriers.isShowing()
                && !suggestionsOuvriers.getItems().isEmpty()
                && !suggestionsOuvriers.getItems().get(0).isDisable()) {
            suggestionsOuvriers.getItems().get(0).fire();
        }
    }

    private void selectionnerOuvrier(Ouvrier ouvrier) {
        responsableSelectionne = ouvrier;
        selectionSuggestionEnCours = true;
        responsableField.setText(nomComplet(ouvrier));
        responsableField.positionCaret(responsableField.getText().length());
        selectionSuggestionEnCours = false;
        suggestionsOuvriers.hide();
    }

    private String nomComplet(Ouvrier ouvrier) {
        return (ouvrier.getPrenom() + " " + ouvrier.getNom()).trim();
    }

    private void charger() {
        try {
            int idPhaseSelectionnee = phaseSelectionnee == null
                    ? -1
                    : phaseSelectionnee.getIdPhase();

            phases.setAll(phaseService.listerParChantier(chantier.getIdChantier()));

            java.util.Map<Integer, List<Tache>> tachesParPhase =
                    tacheService.listerParChantier(chantier.getIdChantier()).stream()
                            .collect(java.util.stream.Collectors.groupingBy(Tache::getIdPhase));
            for (Phase phase : phases) {
                phase.getTaches().addAll(
                        tachesParPhase.getOrDefault(phase.getIdPhase(), List.of()));
            }

            phaseSelectionnee = phases.stream()
                    .filter(phase -> phase.getIdPhase() == idPhaseSelectionnee)
                    .findFirst()
                    .orElse(phases.isEmpty() ? null : phases.get(0));

            phaseTable.getSelectionModel().select(phaseSelectionnee);
            chargerTaches();
            calculerProgression();
        } catch (DatabaseException exception) {
            alerte(I18n.format("phases.error.load", exception.getMessage()));
        }
    }

    private void chargerTaches() {
        try {
            taches.clear();
            if (phaseSelectionnee != null) {
                taches.setAll(tacheService.listerParPhase(phaseSelectionnee.getIdPhase()));
                phaseSelectionnee.getTaches().clear();
                phaseSelectionnee.getTaches().addAll(taches);
            }
            appliquerFiltreTaches();
            calculerProgression();
        } catch (DatabaseException exception) {
            alerte(I18n.format("phases.error.load_tasks", exception.getMessage()));
        }
    }

    private void calculerProgression() {
        int pourcentage = phases.isEmpty()
                ? 0
                : (int) Math.round(phases.stream()
                        .mapToInt(Phase::calculerAvancement)
                        .average()
                        .orElse(0));
        progressionLabel.setText(I18n.format("phases.progress", pourcentage));
    }

    private void ajouterPhase() {
        TextInputDialog dialogue = new TextInputDialog();
        dialogue.setTitle(I18n.get("phases.add_phase.title"));
        dialogue.setHeaderText(I18n.format("phases.add_phase.header", chantier.getNom()));
        dialogue.setContentText(I18n.get("phases.add_phase.prompt"));
        TableContextMenuSupport.styleDialog(dialogue);

        dialogue.showAndWait()
                .filter(nom -> !nom.isBlank())
                .ifPresent(nom -> {
                    try {
                        phaseService.ajouter(new Phase(
                                0,
                                chantier.getIdChantier(),
                                nom.trim(),
                                phases.size() + 1,
                                null,
                                null,
                                "A faire"
                        ));
                        charger();
                        ToastNotification.show(phaseTable, I18n.get("phases.toast.phase_added"));
                        BusEvenementsDonnees.getInstance().notifier(
                                BusEvenementsDonnees.TypeEvenement.PHASE);
                    } catch (DatabaseException exception) {
                        alerte(I18n.format("phases.error.create", exception.getMessage()));
                    }
                });
    }

    private void supprimerPhase() {
        if (!UserSession.getInstance().isAdmin()) {
            alerte(I18n.get("phases.error.delete_admin"));
            return;
        }
        Phase phase = phaseTable.getSelectionModel().getSelectedItem();
        if (phase == null) {
            return;
        }

        try {
            int nombreTaches = phaseService.compterTaches(phase.getIdPhase());
            if (DialogueConfirmationSuppression.estConfirmee(
                    DialogueConfirmationSuppression.pourSuppressionPhase(phase, nombreTaches))) {
                phaseService.supprimer(phase.getIdPhase());
                phaseSelectionnee = null;
                charger();
                ToastNotification.show(phaseTable, I18n.format("phases.toast.phase_deleted", phase.getNom()));
                BusEvenementsDonnees.getInstance().notifier(
                        BusEvenementsDonnees.TypeEvenement.PHASE);
            }
        } catch (DatabaseException | SecurityException exception) {
            alerte(I18n.format("phases.error.delete", exception.getMessage()));
        }
    }

    private void afficherDetailsPhase(Phase phase) {
        ToastNotification.show(phaseTable, I18n.format("phases.details",
                phase.getNom(),
                phase.getOrdre(),
                I18n.translateStatus(phase.getEtat()),
                valeurOuTiret(phase.getDateDebut()),
                valeurOuTiret(phase.getDateFinPrevue()),
                phase.calculerAvancement()));
    }

    private void modifierPhase(Phase phase) {
        phaseTable.getSelectionModel().select(phase);
        TextInputDialog dialogue = new TextInputDialog(phase.getNom());
        dialogue.setTitle(I18n.get("phases.edit_phase.title"));
        dialogue.setHeaderText(I18n.format("phases.edit_phase.header", chantier.getNom()));
        dialogue.setContentText(I18n.get("phases.add_phase.prompt"));
        TableContextMenuSupport.styleDialog(dialogue);

        dialogue.showAndWait()
                .map(String::trim)
                .filter(nom -> !nom.isBlank() && !nom.equals(phase.getNom()))
                .ifPresent(nom -> {
                    String ancienNom = phase.getNom();
                    phase.setNom(nom);
                    try {
                        if (phaseService.modifier(phase)) {
                            charger();
                            ToastNotification.show(phaseTable, I18n.get("phases.toast.phase_updated"));
                            BusEvenementsDonnees.getInstance().notifier(
                                    BusEvenementsDonnees.TypeEvenement.PHASE);
                        } else {
                            phase.setNom(ancienNom);
                            alerte(I18n.get("phases.error.no_update"));
                        }
                    } catch (DatabaseException | IllegalArgumentException exception) {
                        phase.setNom(ancienNom);
                        alerte(I18n.format("phases.error.update", exception.getMessage()));
                    }
                });
    }

    private String valeurOuTiret(LocalDate valeur) {
        return valeur == null ? "—" : I18n.formatDate(valeur);
    }

    private void remplirFormulaire(Tache tache) {
        titreField.setText(tache.getTitre());
        avancementSpinner.getValueFactory().setValue(tache.getAvancement());
        debutPicker.setValue(tache.getDateDebut());
        finPicker.setValue(tache.getDateFinPrevue());

        Ouvrier responsable = ouvriers.stream()
                .filter(ouvrier -> Objects.equals(
                        ouvrier.getIdOuvrier(),
                        tache.getIdOuvrierResponsable()
                ))
                .findFirst()
                .orElse(null);
        selectionnerOuvrierDansFormulaire(responsable);
        chargerHistorique();
    }

    private void selectionnerOuvrierDansFormulaire(Ouvrier ouvrier) {
        suggestionsOuvriers.hide();
        responsableSelectionne = ouvrier;
        selectionSuggestionEnCours = true;
        responsableField.setText(ouvrier == null ? "" : nomComplet(ouvrier));
        selectionSuggestionEnCours = false;
    }

    private void enregistrerTache() {
        if (phaseSelectionnee == null) {
            alerte(I18n.get("phases.error.select_phase"));
            return;
        }

        titreField.getStyleClass().remove("input-invalid");
        responsableField.getStyleClass().remove("input-invalid");
        debutPicker.getStyleClass().remove("input-invalid");
        finPicker.getStyleClass().remove("input-invalid");
        String titre = titreField.getText() == null ? "" : titreField.getText().trim();
        if (titre.isEmpty()) {
            titreField.getStyleClass().add("input-invalid");
            titreField.requestFocus();
            alerte(I18n.get("phases.error.task_title"));
            return;
        }

        if (!responsableField.getText().isBlank() && responsableSelectionne == null) {
            responsableField.getStyleClass().add("input-invalid");
            responsableField.requestFocus();
            alerte(I18n.get("phases.error.pick_worker"));
            return;
        }

        LocalDate debut = debutPicker.getValue();
        LocalDate fin = finPicker.getValue();
        if (debut != null && fin != null && fin.isBefore(debut)) {
            finPicker.getStyleClass().add("input-invalid");
            finPicker.requestFocus();
            alerte(I18n.get("phases.error.dates"));
            return;
        }

        try {
            Tache tache = tacheSelectionnee == null ? new Tache() : tacheSelectionnee;
            tache.setIdPhase(phaseSelectionnee.getIdPhase());
            tache.setTitre(titre);
            tache.setIdOuvrierResponsable(
                    responsableSelectionne == null
                            ? null
                            : responsableSelectionne.getIdOuvrier()
            );
            tache.setDateDebut(debut);
            tache.setDateFinPrevue(fin);
            tache.setAvancement(avancementSpinner.getValue());
            tache.actualiserStatut();

            if (tache.getIdTache() == 0) {
                tacheService.ajouter(tache);
            } else {
                Integer idUtilisateur = UserSession.getInstance().getUtilisateur() == null
                        ? null
                        : UserSession.getInstance().getUtilisateur().getIdUser();
                tacheService.modifierAvancement(
                        tache,
                        idUtilisateur,
                        I18n.get("phases.history.comment")
                );
            }

            chargerTaches();
            ToastNotification.show(tacheTable, I18n.get("phases.toast.task_saved"));
            viderFormulaire();
            BusEvenementsDonnees.getInstance().notifier(
                    BusEvenementsDonnees.TypeEvenement.AVANCEMENT);
        } catch (DatabaseException exception) {
            alerte(I18n.format("phases.error.save", exception.getMessage()));
        }
    }

    private void supprimerTache() {
        if (!UserSession.getInstance().isAdmin()) {
            alerte(I18n.get("phases.error.delete_task_admin"));
            return;
        }
        supprimerTache(tacheSelectionnee);
    }

    private void supprimerTache(Tache cible) {
        if (!UserSession.getInstance().isAdmin()) {
            alerte(I18n.get("phases.error.delete_task_admin"));
            return;
        }
        if (cible == null) {
            return;
        }

        if (DialogueConfirmationSuppression.estConfirmee(
                DialogueConfirmationSuppression.pourSuppressionTache(cible))) {
            try {
                tacheService.supprimer(cible.getIdTache());
                if (cible == tacheSelectionnee) {
                    viderFormulaire();
                }
                chargerTaches();
                ToastNotification.show(tacheTable, I18n.get("phases.toast.task_deleted"));
                BusEvenementsDonnees.getInstance().notifier(
                        BusEvenementsDonnees.TypeEvenement.TACHE);
            } catch (DatabaseException | SecurityException exception) {
                alerte(I18n.format("phases.error.delete", exception.getMessage()));
            }
        }
    }

    private void chargerHistorique() {
        if (tacheSelectionnee == null) {
            historique.clear();
            return;
        }

        try {
            historique.setAll(historiqueService.listerParTache(tacheSelectionnee.getIdTache()));
            historiqueList.setItems(historique);
        } catch (DatabaseException exception) {
            historiqueList.getItems().clear();
            alerte(I18n.format("phases.error.history", exception.getMessage()));
        }
    }

    private void viderFormulaire() {
        tacheSelectionnee = null;
        tacheTable.getSelectionModel().clearSelection();
        titreField.clear();
        selectionnerOuvrierDansFormulaire(null);
        debutPicker.setValue(null);
        finPicker.setValue(null);
        avancementSpinner.getValueFactory().setValue(0);
        historique.clear();
    }

    private void alerte(String texte) {
        messageLabel.setText(texte);
        messageLabel.getStyleClass().setAll("feedback-danger");
    }
}
