package com.chantier.controller;

import com.chantier.dao.OuvrierDAO;
import com.chantier.dao.PhaseDAO;
import com.chantier.dao.TacheDAO;
import com.chantier.dao.TacheHistoriqueDAO;
import com.chantier.model.Chantier;
import com.chantier.model.Ouvrier;
import com.chantier.model.Phase;
import com.chantier.model.Tache;
import com.chantier.model.TacheHistorique;
import com.chantier.model.filtre.CriteresFiltrageTache;
import com.chantier.service.FiltresMetier;
import com.chantier.util.SessionManager;
import com.chantier.util.BusEvenementsDonnees;
import com.chantier.view.dialogs.DialogueConfirmationSuppression;
import com.chantier.view.dialogs.DialogueFicheTache;
import com.chantier.view.menus.MenusContextuels;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Side;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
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

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class PhaseTacheController {
    private static final DateTimeFormatter HISTORIQUE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final PhaseDAO phaseDAO = new PhaseDAO();
    private final TacheDAO tacheDAO = new TacheDAO();
    private final TacheHistoriqueDAO historiqueDAO = new TacheHistoriqueDAO();
    private final OuvrierDAO ouvrierDAO = new OuvrierDAO();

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
        stage.setScene(new Scene(construireVue(), 1180, 760));

        charger();
        stage.showAndWait();
    }

    private BorderPane construireVue() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(18));
        root.setStyle("-fx-background-color:#F8FAFC;-fx-font-family:'Segoe UI';");

        Label titre = new Label("Phases et tâches — " + chantier.getNom());
        titre.setStyle("-fx-font-size:20px;-fx-font-weight:bold;");
        Button fermer = new Button("Fermer");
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
        ajouterPhase.setOnAction(event -> ajouterPhase());
        supprimerPhase.setOnAction(event -> supprimerPhase());

        VBox panneauPhases = new VBox(
                10,
                new Label("PHASES"),
                phaseTable,
                new HBox(8, ajouterPhase, supprimerPhase)
        );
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
        phaseTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        phaseTable.getColumns().add(colPhase("Ordre", phase -> Integer.toString(phase.getOrdre())));
        phaseTable.getColumns().add(colPhase("Phase", Phase::getNom));
        phaseTable.getColumns().add(colPhase("État", Phase::getEtat));
        phaseTable.getColumns().add(colPhase(
                "Avancement",
                phase -> phase.calculerAvancement() + " %"
        ));
        phaseTable.setItems(phases);
        // Itération 3 (évolution 3) : menu contextuel sur les lignes de phases.
        phaseTable.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(Phase item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setContextMenu(null);
                    return;
                }
                setOnContextMenuRequested(event -> table.getSelectionModel().select(item));
                setContextMenu(MenusContextuels.pourPhase(item, phaseTable.getSelectionModel()::select));
            }
        });
        phaseTable.getSelectionModel().selectedItemProperty().addListener((observable, oldPhase, newPhase) -> {
            phaseSelectionnee = newPhase;
            tacheSelectionnee = null;
            chargerTaches();
            viderFormulaire();
        });
    }

    private void construireTableTaches() {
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
        // Itération 3 (évolution 3) : menu contextuel dynamique sur les lignes de tâches.
        tacheTable.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(Tache item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setContextMenu(null);
                    return;
                }
                setOnContextMenuRequested(event -> table.getSelectionModel().select(item));
                setContextMenu(MenusContextuels.pourTache(
                        item,
                        tacheTable.getSelectionModel()::select,
                        PhaseTacheController.this::supprimerTache,
                        PhaseTacheController.this::afficherHistoriqueTache,
                        PhaseTacheController.this::afficherFicheTache));
            }
        });
        tacheTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldTache, newTache) -> {
                    tacheSelectionnee = newTache;
                    if (newTache != null) {
                        remplirFormulaire(newTache);
                    }
                }
        );
    }

    /**
     * Itération 3 (évolution 3) : ouvre la fiche détaillée en lecture seule
     * d'une tâche, historique d'avancement compris.
     */
    private void afficherFicheTache(Tache tache) {
        try {
            DialogueFicheTache.afficher(tache, historiqueDAO.listerParTache(tache.getIdTache()));
        } catch (SQLException exception) {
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
            ouvriers.setAll(ouvrierDAO.afficherTous());
        } catch (SQLException exception) {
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

            phases.setAll(phaseDAO.listerParChantier(chantier.getIdChantier()));

            // Itération 3 (évolution 4) : les tâches du chantier sont chargées en
            // UNE seule jointure SQL (au lieu d'une requête par phase), puis
            // regroupées en mémoire par phase.
            java.util.Map<Integer, java.util.List<Tache>> tachesParPhase =
                    tacheDAO.listerParChantier(chantier.getIdChantier()).stream()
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
        } catch (SQLException exception) {
            alerte("Chargement impossible : " + exception.getMessage());
        }
    }

    private void chargerTaches() {
        try {
            taches.clear();
            if (phaseSelectionnee != null) {
                taches.setAll(tacheDAO.listerParPhase(phaseSelectionnee.getIdPhase()));
                phaseSelectionnee.getTaches().clear();
                phaseSelectionnee.getTaches().addAll(taches);
            }
            // Itération 3 : le prédicat de filtre est réappliqué sur la nouvelle liste.
            appliquerFiltreTaches();
            calculerProgression();
        } catch (SQLException exception) {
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
                        phaseDAO.ajouter(new Phase(
                                0,
                                chantier.getIdChantier(),
                                nom.trim(),
                                phases.size() + 1,
                                null,
                                null,
                                "A faire"
                        ));
                        charger();
                        // Itération 3 : rafraîchissement temps réel du tableau de bord.
                        BusEvenementsDonnees.getInstance().notifier(
                                BusEvenementsDonnees.TypeEvenement.PHASE);
                    } catch (SQLException exception) {
                        alerte("Création impossible : " + exception.getMessage());
                    }
                });
    }

    private void supprimerPhase() {
        Phase phase = phaseTable.getSelectionModel().getSelectedItem();
        if (phase == null) {
            return;
        }

        try {
            int nombreTaches = phaseDAO.compterTaches(phase.getIdPhase());
            // Itération 3 (évolution 3) : dialogue de confirmation structuré.
            if (DialogueConfirmationSuppression.pourSuppressionPhase(phase, nombreTaches)
                    .map(bouton -> bouton == ButtonType.OK)
                    .orElse(false)) {
                phaseDAO.supprimer(phase.getIdPhase());
                phaseSelectionnee = null;
                charger();
                // Itération 3 : la suppression en cascade impacte les statistiques.
                BusEvenementsDonnees.getInstance().notifier(
                        BusEvenementsDonnees.TypeEvenement.PHASE);
            }
        } catch (SQLException exception) {
            alerte("Suppression impossible : " + exception.getMessage());
        }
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

        String titre = titreField.getText() == null ? "" : titreField.getText().trim();
        if (titre.isEmpty()) {
            alerte("Le titre de la tâche est obligatoire.");
            return;
        }

        if (!responsableField.getText().isBlank() && responsableSelectionne == null) {
            alerte("Choisissez un ouvrier dans les suggestions.");
            return;
        }

        LocalDate debut = debutPicker.getValue();
        LocalDate fin = finPicker.getValue();
        if (debut != null && fin != null && fin.isBefore(debut)) {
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
                tacheDAO.ajouter(tache);
            } else {
                Integer idUtilisateur = SessionManager.getUtilisateur() == null
                        ? null
                        : SessionManager.getUtilisateur().getIdUser();
                tacheDAO.modifierAvancement(
                        tache,
                        idUtilisateur,
                        "Mise à jour depuis le suivi du chantier"
                );
            }

            int idTacheEnregistree = tache.getIdTache();
            chargerTaches();
            // Itération 3 : la recherche s'appuie désormais sur la liste filtrée.
            tachesFiltrees.stream()
                    .filter(element -> element.getIdTache() == idTacheEnregistree)
                    .findFirst()
                    .ifPresent(tacheTable.getSelectionModel()::select);
            // Itération 3 : avancement et statuts modifiés → rafraîchir le tableau de bord.
            BusEvenementsDonnees.getInstance().notifier(
                    BusEvenementsDonnees.TypeEvenement.AVANCEMENT);
        } catch (SQLException exception) {
            alerte("Enregistrement impossible : " + exception.getMessage());
        }
    }

    /** Supprime la tâche sélectionnée (bouton « Supprimer » de l'en-tête). */
    private void supprimerTache() {
        supprimerTache(tacheSelectionnee);
    }

    /**
     * Supprime la tâche fournie après confirmation structurée.
     * Paramétrique afin d'être réutilisable par le menu contextuel (clic droit).
     */
    private void supprimerTache(Tache cible) {
        if (cible == null) {
            return;
        }

        // Itération 3 (évolution 3) : dialogue de confirmation structuré.
        if (DialogueConfirmationSuppression.pourSuppressionTache(cible)
                .map(bouton -> bouton == ButtonType.OK)
                .orElse(false)) {
            try {
                tacheDAO.supprimer(cible.getIdTache());
                if (cible == tacheSelectionnee) {
                    viderFormulaire();
                }
                chargerTaches();
                // Itération 3 : la suppression d'une tâche modifie la répartition.
                BusEvenementsDonnees.getInstance().notifier(
                        BusEvenementsDonnees.TypeEvenement.TACHE);
            } catch (SQLException exception) {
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
            historique.setAll(historiqueDAO.listerParTache(tacheSelectionnee.getIdTache()));
            historiqueList.setItems(historique);
        } catch (SQLException exception) {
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
        messageLabel.setStyle("-fx-text-fill:#B91C1C;");
    }
}
