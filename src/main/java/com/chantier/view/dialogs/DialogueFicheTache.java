package com.chantier.view.dialogs;

import com.chantier.model.Tache;
import com.chantier.model.TacheHistorique;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * Fiche détaillée en lecture seule d'une tâche (itération 3, évolution 3).
 *
 * <p>Présente les informations de la tâche ainsi que l'historique de son
 * avancement. Boîte de dialogue JavaFX structurée ({@link Dialog}).</p>
 */
public final class DialogueFicheTache {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HISTORIQUE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private DialogueFicheTache() {
        // Classe utilitaire : non instanciable.
    }

    /**
     * Ouvre la fiche détaillée de la tâche fournie.
     *
     * @param tache      la tâche à présenter (non nulle)
     * @param historique l'historique d'avancement de la tâche, possiblement vide
     */
    public static void afficher(Tache tache, List<TacheHistorique> historique) {
        Objects.requireNonNull(tache, "La tâche à consulter ne peut pas être nulle.");

        Dialog<ButtonType> dialogue = new Dialog<>();
        dialogue.setTitle("Fiche tâche");
        dialogue.setHeaderText(tache.getTitre());

        ButtonType fermer = new ButtonType("Fermer", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogue.getDialogPane().getButtonTypes().setAll(fermer);

        VBox contenu = new VBox(construireGrille(tache), construireHistorique(historique));
        contenu.setPadding(new Insets(16));
        dialogue.getDialogPane().setContent(contenu);
        dialogue.getDialogPane().setMinWidth(460);

        dialogue.showAndWait();
    }

    /** Construit la grille clé/valeur des informations de la tâche. */
    private static GridPane construireGrille(Tache tache) {
        GridPane grille = new GridPane();
        grille.setHgap(18);
        grille.setVgap(10);

        int ligne = 0;
        ligne = ajouterLigne(grille, ligne, "Responsable", texteOuTiret(tache.getNomResponsable()));
        ligne = ajouterLigne(grille, ligne, "Statut", statutAffiche(tache));
        ligne = ajouterLigne(grille, ligne, "Avancement", tache.getAvancement() + " %");
        ligne = ajouterLigne(grille, ligne, "Date de début", formaterDate(tache.getDateDebut()));
        ligne = ajouterLigne(grille, ligne, "Date de fin prévue", formaterDate(tache.getDateFinPrevue()));
        ajouterLigne(grille, ligne, "Date de fin réelle", formaterDate(tache.getDateFinReelle()));

        return grille;
    }

    /** Construit la table de l'historique d'avancement, ou un message si vide. */
    private static VBox construireHistorique(List<TacheHistorique> historique) {
        VBox zone = new VBox(8);

        Label titre = new Label("Historique d'avancement");
        titre.setStyle("-fx-font-weight:bold;-fx-font-size:13px;");
        zone.getChildren().add(titre);
        zone.getChildren().add(new Separator());

        if (historique == null || historique.isEmpty()) {
            Label vide = new Label("Aucune modification d'avancement enregistrée.");
            vide.setStyle("-fx-text-fill:#64748B;");
            zone.getChildren().add(vide);
            return zone;
        }

        TableColumn<TacheHistorique, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(cell -> {
            LocalDateTime date = cell.getValue().getDateModification();
            return new ReadOnlyStringWrapper(
                    date == null ? "—" : date.format(HISTORIQUE_FMT));
        });

        TableColumn<TacheHistorique, String> auteurCol = new TableColumn<>("Auteur");
        auteurCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(texteOuTiret(cell.getValue().getNomUtilisateur())));

        TableColumn<TacheHistorique, String> evolutionCol = new TableColumn<>("Avancement");
        evolutionCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        cell.getValue().getAvancementAvant() + " % → "
                                + cell.getValue().getAvancementApres() + " %"));

        TableColumn<TacheHistorique, String> commentaireCol = new TableColumn<>("Commentaire");
        commentaireCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(texteOuTiret(cell.getValue().getCommentaire())));

        TableView<TacheHistorique> table =
                new TableView<>(FXCollections.observableArrayList(historique));
        table.getColumns().setAll(List.of(dateCol, auteurCol, evolutionCol, commentaireCol));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(200);
        table.setPlaceholder(new Label("Aucune entrée."));

        zone.getChildren().add(table);
        return zone;
    }

    /** Ajoute une ligne clé/valeur et retourne le numéro de la ligne suivante. */
    private static int ajouterLigne(GridPane grille, int ligne, String cle, String valeur) {
        Label cleLabel = new Label(cle);
        cleLabel.setStyle("-fx-text-fill:#64748B;-fx-font-weight:bold;");
        grille.add(cleLabel, 0, ligne);
        grille.add(new Label(valeur), 1, ligne);
        return ligne + 1;
    }

    /** Statut affiché : « En retard » si échéance dépassée, sinon le statut stocké. */
    private static String statutAffiche(Tache tache) {
        return tache.estEnRetard() ? "En retard" : texteOuTiret(tache.getStatut());
    }

    /** Retourne la valeur ou un tiret cadratin si absente/vide. */
    private static String texteOuTiret(String valeur) {
        return (valeur == null || valeur.isBlank()) ? "—" : valeur;
    }

    /** Formate une date au format français ou retourne un tiret. */
    private static String formaterDate(LocalDate date) {
        return date == null ? "—" : date.format(DATE_FMT);
    }
}