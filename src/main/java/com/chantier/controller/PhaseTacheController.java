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
import com.chantier.util.DatabaseException;
import com.chantier.util.BusEvenementsDonnees;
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
import javafx.geometry.Side;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Spinner;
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
    // Itération 3 (évolution 2) : liste filtrée affichage des tâches, filtre temps réel.
    private final FilteredList<Tache> tachesFiltrees = new FilteredList<>(taches, tache -> true);
    private final ObservableList<Ouvrier> ouvriers = FXCollections.observableArrayList();
    private final ObservableList<TacheHistorique> historique = FXCollections.observableArrayList();

    // Itération 3 (évolution 2) : contrôles de filtrage des tâches.
    private final TextField filtreTitreField = new TextField();
    private final javafx.scene.control.ComboBox<String> filtreStatutBox = new javafx.scene.control.ComboBox<>();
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
    private final Label progressionLabel = new Label("Avancement du chantier : 0 %");
    private final Label messageLabel = new Label();

    private Chantier chantier;
    private Phase phaseSelectionnee;
    private Tache tacheSelectionnee;
    private Ouvrier responsableSelectionne;
    private boolean selectionSuggestionEnCours;

    public void ouvrir(Chantier chantier, Window owner) {
        this.chantier = chantier;

        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle("Phases et tâches — " + chantier.getNom());
        stage.setMinWidth(1050);
        stage.setMinHeight(700);
        Scene scene = new Scene(construireVue(), 1180, 760);
        scene.getStylesheets().add(
                Objects.requireNonNull(getClass().getResource("/css/style.css")).toExternalForm()
        );
        stage.setScene(scene);

        charger();
        stage.showAndWait();
    }

    private BorderPane construireVue() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("phase-task-root");
        root.setPadding(new Insets(18));

        Label titre = new Label("Phases et tâches — " + chantier.getNom());
        titre.getStyleClass().add("phase-task-title");
        Button fermer = new Button("Fermer");
        fermer.getStyleClass().add("btn-secondary");
        fermer.setOnAction(event -> ((Stage) root.getScene().getWindow()).close());

        HBox haut = new HBox(14, titre, progressionLabel, fermer);
        haut.setPadding(new Insets(0, 0, 14, 0));
        root.setTop(haut);

        construireTablePhases();
        construireTableTaches();
        chargerOuvriers();
        configurerRechercheOuvrier();

        Button ajouterPhase = new Button("Ajouter une phase");
        Button supprimerPhase = new Button("Supprimer la phase");
        ajouterPhase.getStyleClass().add("btn-primary");
        supprimerPhase.getStyleClass().add("btn-danger-ghost");
        boolean admin = UserSession.getInstance().isAdmin();
        supprimerPhase.setVisible(admin);
        supprimerPhase.setManaged(admin);
        ajouterPhase.setOnAction(event -> ajouterPhase());
        supprimerPhase.setOnAction(event -> supprimerPhase());

        VBox panneauPhases = new VBox(
                10,
                new Label("PHASES"),
                phaseTable,
                new HBox(8, ajouterPhase, supprimerPhase)
        );
        panneauPhases.getStyleClass().add("panel");
        panneauPhases.setPadding(new Insets(12));
        panneauPhases.setPrefWidth(310);

        responsableField.setPromptText("Tapez le nom d'un ouvrier...");
        finPicker.setPromptText("Date prévue");
        debutPicker.setPromptText("Date de début");
        avancementSpinner.setEditable(true);

        GridPane formulaire = new GridPane();
        formulaire.setHgap(8);
        formulaire.setVgap(8);
        formulaire.add(new Label("Tâche *"), 0, 0);
        formulaire.add(titreField, 1, 0);
        formulaire.add(new Label("Responsable"), 0, 1);
        formulaire.add(responsableField, 1, 1);
        formulaire.add(new Label("Début"), 0, 2);
        formulaire.add(debutPicker, 1, 2);
        formulaire.add(new Label("Fin prévue"), 0, 3);
        formulaire.add(finPicker, 1, 3);
        formulaire.add(new Label("Avancement (%)"), 0, 4);
        formulaire.add(avancementSpinner, 1, 4);

        Button enregistrer = new Button("Enregistrer la tâche");
        Button nouvelle = new Button("Nouvelle tâche");
        Button supprimer = new Button("Supprimer");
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
                        .orElse("Utilisateur supprimé");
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
                new Label("TÂCHES DE LA PHASE"),
                construireBarreFiltresTaches(),
                tacheTable,
                new Label("Détail de la tâche"),
                formulaire,
                actions,
                new Label("Historique de l'avancement"),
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

    /**
     * Itération 3 (évolution 2) : construit la barre de filtrage multicritères
     * des tâches (texte, statut, plage de dates, seuil d'avancement, compteur,
     * réinitialisation). Chaque contrôle déclenche un filtre temps réel.
     */
    private HBox construireBarreFiltresTaches() {
        filtreTitreField.setPromptText("Filtrer par titre ou responsable...");
        filtreTitreField.setPrefColumnCount(14);
        filtreTitreField.textProperty().addListener((obs, o, n) -> appliquerFiltreTaches());

        filtreStatutBox.getItems().setAll(
                "Tous", "A faire", "En cours", "Terminée", "En retard");
        filtreStatutBox.setValue("Tous");
        filtreStatutBox.valueProperty().addListener((obs, o, n) -> appliquerFiltreTaches());

        filtreDebutPicker.setPromptText("Du");
        filtreFinPicker.setPromptText("Au");
        filtreDebutPicker.valueProperty().addListener((obs, o, n) -> appliquerFiltreTaches());
        filtreFinPicker.valueProperty().addListener((obs, o, n) -> appliquerFiltreTaches());

        filtreAvancementMinSpinner.setEditable(true);
        filtreAvancementMaxSpinner.setEditable(true);
        filtreAvancementMinSpinner.valueProperty().addListener((obs, o, n) -> appliquerFiltreTaches());
        filtreAvancementMaxSpinner.valueProperty().addListener((obs, o, n) -> appliquerFiltreTaches());

        Button reinitialiser = new Button("Réinitialiser");
        reinitialiser.setOnAction(event -> reinitialiserFiltresTaches());

        filtreCompteurLabel.setStyle("-fx-text-fill:#64748B;");

        HBox barre = new HBox(6,
                filtreTitreField, filtreStatutBox,
                filtreDebutPicker, filtreFinPicker,
                new Label("Av. min"), filtreAvancementMinSpinner,
                new Label("max"), filtreAvancementMaxSpinner,
                reinitialiser, filtreCompteurLabel);
        barre.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        return barre;
    }

    /** Recalcule le prédicat combiné de filtrage des tâches via {@link FiltresMetier}. */
    private void appliquerFiltreTaches() {
        CriteresFiltrageTache criteres = new CriteresFiltrageTache(
                filtreTitreField.getText(),
                filtreStatutBox.getValue(),
                filtreDebutPicker.getValue(),
                filtreFinPicker.getValue(),
                filtreAvancementMinSpinner.getValue(),
                filtreAvancementMaxSpinner.getValue());
        tachesFiltrees.setPredicate(FiltresMetier.predicatTache(criteres));
        filtreCompteurLabel.setText(tachesFiltrees.size() + " / " + taches.size() + " tâche(s)");
    }

    /** Remet tous les filtres de tâches à leur état neutre. */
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
        phaseTable.getColumns().add(colPhase("Ordre", phase -> Integer.toString(phase.getOrdre())));
        phaseTable.getColumns().add(colPhase("Phase", Phase::getNom));
        phaseTable.getColumns().add(colPhase("État", Phase::getEtat));
        phaseTable.getColumns().add(colPhase(
                "Avancement",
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
        TableColumn<Tache, String> titreCol = new TableColumn<>("Tâche");
        titreCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getTitre()));

        TableColumn<Tache, String> responsableCol = new TableColumn<>("Responsable");
        responsableCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(Optional.ofNullable(
                        cell.getValue().getNomResponsable()
                ).orElse("Non attribué")));

        TableColumn<Tache, String> avancementCol = new TableColumn<>("Avancement");
        avancementCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getAvancement() + " %"));

        TableColumn<Tache, String> etatCol = new TableColumn<>("État");
        etatCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        cell.getValue().estEnRetard()
                                ? "En retard"
                                : cell.getValue().getStatut()
                ));

        tacheTable.getColumns().addAll(List.of(titreCol, responsableCol, avancementCol, etatCol));
        tacheTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        // Itération 3 (évolution 2) : la table affiche la liste filtrée des tâches.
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
                "Historique d'avancement",
                this::afficherHistoriqueTache
        );
    }

    /**
     * Itération 3 (évolution 3) : ouvre la fiche détaillée en lecture seule
     * d'une tâche, historique d'avancement compris.
     */
    private void afficherFicheTache(Tache tache) {
        try {
            DialogueFicheTache.afficher(
                    tache,
                    historiqueService.listerParTache(tache.getIdTache()));
        } catch (DatabaseException exception) {
            alerte("Historique indisponible : " + exception.getMessage());
        }
    }

    /**
     * Itération 3 (évolution 3) : sélectionne la tâche et recharge son
     * historique dans la liste existante (action « Historique d'avancement »).
     */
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
            alerte("Chargement des ouvriers impossible : " + exception.getMessage());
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
            MenuItem aucuneCorrespondance = new MenuItem("Aucun ouvrier actif trouvé");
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

            // Itération 3 (évolution 4) : les tâches du chantier sont chargées en
            // UNE seule jointure SQL (au lieu d'une requête par phase), puis
            // regroupées en mémoire par phase.
            java.util.Map<Integer, java.util.List<Tache>> tachesParPhase =
                    tacheService.listerParChantier(chantier.getIdChantier()).stream()
                            .collect(java.util.stream.Collectors.groupingBy(Tache::getIdPhase));
            for (Phase phase : phases) {
                phase.getTaches().addAll(
                        tachesParPhase.getOrDefault(phase.getIdPhase(), java.util.List.of()));
            }

            phaseSelectionnee = phases.stream()
                    .filter(phase -> phase.getIdPhase() == idPhaseSelectionnee)
                    .findFirst()
                    .orElse(phases.isEmpty() ? null : phases.get(0));

            phaseTable.getSelectionModel().select(phaseSelectionnee);
            chargerTaches();
            calculerProgression();
        } catch (DatabaseException exception) {
            alerte("Chargement impossible : " + exception.getMessage());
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
            // Itération 3 : le prédicat de filtre est réappliqué sur la nouvelle liste.
            appliquerFiltreTaches();
            calculerProgression();
        } catch (DatabaseException exception) {
            alerte("Chargement des tâches impossible : " + exception.getMessage());
        }
    }

    private void calculerProgression() {
        int pourcentage = phases.isEmpty()
                ? 0
                : (int) Math.round(phases.stream()
                        .mapToInt(Phase::calculerAvancement)
                        .average()
                        .orElse(0));
        progressionLabel.setText("Avancement du chantier : " + pourcentage + " %");
    }

    private void ajouterPhase() {
        TextInputDialog dialogue = new TextInputDialog();
        dialogue.setTitle("Nouvelle phase");
        dialogue.setHeaderText("Créer une phase dans " + chantier.getNom());
        dialogue.setContentText("Nom de la phase :");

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
                        ToastNotification.show(phaseTable, "Phase ajoutée avec succès.");
                        BusEvenementsDonnees.getInstance().notifier(
                                BusEvenementsDonnees.TypeEvenement.PHASE);
                    } catch (DatabaseException exception) {
                        alerte("Création impossible : " + exception.getMessage());
                    }
                });
    }

    private void supprimerPhase() {
        if (!UserSession.getInstance().isAdmin()) {
            alerte("La suppression des phases est réservée aux administrateurs.");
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
                ToastNotification.show(phaseTable, "Phase « " + phase.getNom() + " » supprimée.");
                // Itération 3 : la suppression en cascade impacte les statistiques.
                BusEvenementsDonnees.getInstance().notifier(
                        BusEvenementsDonnees.TypeEvenement.PHASE);
            }
        } catch (DatabaseException | SecurityException exception) {
            alerte("Suppression impossible : " + exception.getMessage());
        }
    }

    private void afficherDetailsPhase(Phase phase) {
        ToastNotification.show(phaseTable, phase.getNom() + " · Ordre : " + phase.getOrdre()
                        + "\nÉtat : " + phase.getEtat()
                        + "\nDébut : " + valeurOuTiret(phase.getDateDebut())
                        + "\nFin prévue : " + valeurOuTiret(phase.getDateFinPrevue())
                        + "\nAvancement : " + phase.calculerAvancement() + " %");
    }

    private void modifierPhase(Phase phase) {
        phaseTable.getSelectionModel().select(phase);
        TextInputDialog dialogue = new TextInputDialog(phase.getNom());
        dialogue.setTitle("Modifier la phase");
        dialogue.setHeaderText("Modifier la phase du chantier " + chantier.getNom());
        dialogue.setContentText("Nom de la phase :");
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
                            ToastNotification.show(phaseTable, "Phase modifiée avec succès.");
                            BusEvenementsDonnees.getInstance().notifier(
                                    BusEvenementsDonnees.TypeEvenement.PHASE);
                        } else {
                            phase.setNom(ancienNom);
                            alerte("Aucune modification de la phase n'a été enregistrée.");
                        }
                    } catch (DatabaseException | IllegalArgumentException exception) {
                        phase.setNom(ancienNom);
                        alerte("Modification impossible : " + exception.getMessage());
                    }
                });
    }

    private String valeurOuTiret(Object valeur) {
        return valeur == null ? "—" : valeur.toString();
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
            alerte("Sélectionnez d'abord une phase.");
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
            alerte("Le titre de la tâche est obligatoire.");
            return;
        }

        if (!responsableField.getText().isBlank() && responsableSelectionne == null) {
            responsableField.getStyleClass().add("input-invalid");
            responsableField.requestFocus();
            alerte("Choisissez un ouvrier dans les suggestions.");
            return;
        }

        LocalDate debut = debutPicker.getValue();
        LocalDate fin = finPicker.getValue();
        if (debut != null && fin != null && fin.isBefore(debut)) {
            finPicker.getStyleClass().add("input-invalid");
            finPicker.requestFocus();
            alerte("La date de fin doit être postérieure à la date de début.");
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
                        "Mise à jour depuis le suivi du chantier"
                );
            }

            chargerTaches();
            ToastNotification.show(tacheTable, "Tâche enregistrée avec succès.");
            viderFormulaire();
            BusEvenementsDonnees.getInstance().notifier(
                    BusEvenementsDonnees.TypeEvenement.AVANCEMENT);
        } catch (DatabaseException exception) {
            alerte("Enregistrement impossible : " + exception.getMessage());
        }
    }

    /** Supprime la tâche sélectionnée (bouton « Supprimer » de l'en-tête). */
    private void supprimerTache() {
        if (!UserSession.getInstance().isAdmin()) {
            alerte("La suppression des tâches est réservée aux administrateurs.");
            return;
        }
        supprimerTache(tacheSelectionnee);
    }

    private void supprimerTache(Tache cible) {
        if (!UserSession.getInstance().isAdmin()) {
            alerte("La suppression des tâches est réservée aux administrateurs.");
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
                ToastNotification.show(tacheTable, "Tâche supprimée.");
                BusEvenementsDonnees.getInstance().notifier(
                        BusEvenementsDonnees.TypeEvenement.TACHE);
            } catch (DatabaseException | SecurityException exception) {
                alerte("Suppression impossible : " + exception.getMessage());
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
            alerte("Historique indisponible : " + exception.getMessage());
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
