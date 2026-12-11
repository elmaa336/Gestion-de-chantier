package com.chantier.view.dialogs;

import com.chantier.model.Tache;
import com.chantier.model.TacheHistorique;
import com.chantier.util.AppPreferences;
import com.chantier.util.I18n;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

public final class DialogueFicheTache {

    private static final DateTimeFormatter HISTORIQUE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private DialogueFicheTache() {
    }

    public static void afficher(Tache tache, List<TacheHistorique> historique) {
        Objects.requireNonNull(tache, "La tâche à consulter ne peut pas être nulle.");

        Dialog<ButtonType> dialogue = new Dialog<>();
        dialogue.setTitle(I18n.get("dialog.task.title"));
        dialogue.setHeaderText(tache.getTitre());

        ButtonType fermer = new ButtonType(I18n.get("common.close"), ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogue.getDialogPane().getButtonTypes().setAll(fermer);

        VBox contenu = new VBox(12, construireGrille(tache), construireHistorique(historique));
        contenu.setPadding(new Insets(16));
        dialogue.getDialogPane().setContent(contenu);
        dialogue.getDialogPane().setMinWidth(460);
        AppPreferences.applyTo(dialogue);
        if (dialogue.getDialogPane().lookupButton(fermer) instanceof Button closeBtn) {
            closeBtn.getStyleClass().add("btn-secondary");
        }

        dialogue.showAndWait();
    }

    private static GridPane construireGrille(Tache tache) {
        GridPane grille = new GridPane();
        grille.setHgap(18);
        grille.setVgap(10);

        int ligne = 0;
        ligne = ajouterLigne(grille, ligne, I18n.get("dialog.task.assignee"), texteOuTiret(tache.getNomResponsable()));
        ligne = ajouterLigne(grille, ligne, I18n.get("dialog.task.status"), statutAffiche(tache));
        ligne = ajouterLigne(grille, ligne, I18n.get("dialog.task.progress"), tache.getAvancement() + " %");
        ligne = ajouterLigne(grille, ligne, I18n.get("dialog.task.start"), I18n.formatDate(tache.getDateDebut()));
        ligne = ajouterLigne(grille, ligne, I18n.get("dialog.task.end_planned"), I18n.formatDate(tache.getDateFinPrevue()));
        ajouterLigne(grille, ligne, I18n.get("dialog.task.end_actual"), I18n.formatDate(tache.getDateFinReelle()));

        return grille;
    }

    private static VBox construireHistorique(List<TacheHistorique> historique) {
        VBox zone = new VBox(8);

        Label titre = new Label(I18n.get("dialog.task.history"));
        titre.getStyleClass().add("dialog-section-heading");
        zone.getChildren().addAll(titre, new Separator());

        if (historique == null || historique.isEmpty()) {
            Label vide = new Label(I18n.get("dialog.task.history_empty"));
            vide.getStyleClass().add("dialog-muted-note");
            zone.getChildren().add(vide);
            return zone;
        }

        TableColumn<TacheHistorique, String> dateCol = new TableColumn<>(I18n.get("dialog.task.col.date"));
        dateCol.setCellValueFactory(cell -> {
            LocalDateTime date = cell.getValue().getDateModification();
            return new ReadOnlyStringWrapper(date == null ? "—" : date.format(HISTORIQUE_FMT));
        });

        TableColumn<TacheHistorique, String> auteurCol = new TableColumn<>(I18n.get("dialog.task.col.author"));
        auteurCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(texteOuTiret(cell.getValue().getNomUtilisateur())));

        TableColumn<TacheHistorique, String> evolutionCol = new TableColumn<>(I18n.get("dialog.task.col.progress"));
        evolutionCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        cell.getValue().getAvancementAvant() + " % → "
                                + cell.getValue().getAvancementApres() + " %"));

        TableColumn<TacheHistorique, String> commentaireCol = new TableColumn<>(I18n.get("dialog.task.col.comment"));
        commentaireCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(texteOuTiret(cell.getValue().getCommentaire())));

        TableView<TacheHistorique> table =
                new TableView<>(FXCollections.observableArrayList(historique));
        table.getColumns().setAll(List.of(dateCol, auteurCol, evolutionCol, commentaireCol));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(200);
        table.setPlaceholder(new Label(I18n.get("dialog.task.history_placeholder")));

        zone.getChildren().add(table);
        return zone;
    }

    private static int ajouterLigne(GridPane grille, int ligne, String cle, String valeur) {
        Label cleLabel = new Label(cle);
        cleLabel.getStyleClass().add("dialog-field-key");
        grille.add(cleLabel, 0, ligne);
        grille.add(new Label(valeur), 1, ligne);
        return ligne + 1;
    }

    private static String statutAffiche(Tache tache) {
        String canonical = tache.estEnRetard() ? "En retard" : tache.getStatut();
        return canonical == null || canonical.isBlank() ? "—" : I18n.translateStatus(canonical);
    }

    private static String texteOuTiret(String valeur) {
        return (valeur == null || valeur.isBlank()) ? "—" : valeur;
    }
}
