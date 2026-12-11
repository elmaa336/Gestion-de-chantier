package com.chantier.view.dialogs;

import com.chantier.model.Chantier;
import com.chantier.model.Phase;
import com.chantier.model.Tache;
import com.chantier.util.AppPreferences;
import com.chantier.util.I18n;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;

import java.util.Objects;
import java.util.Optional;

public final class DialogueConfirmationSuppression {

    private DialogueConfirmationSuppression() {
    }

    public static Optional<ButtonType> pourSuppressionChantier(
            Chantier chantier, int nombrePhases, int nombreTaches) {
        Objects.requireNonNull(chantier, "Le chantier à supprimer ne peut pas être nul.");

        String message = I18n.format("dialog.delete.site.message",
                chantier.getNom(), nombrePhases, nombreTaches);

        return afficherConfirmation(
                I18n.get("dialog.delete.site.title"),
                I18n.get("dialog.delete.site.header"),
                message);
    }

    public static Optional<ButtonType> pourSuppressionPhase(
            Phase phase, int nombreTaches) {
        Objects.requireNonNull(phase, "La phase à supprimer ne peut pas être nulle.");

        String message = I18n.format("dialog.delete.phase.message",
                phase.getNom(), nombreTaches);

        return afficherConfirmation(
                I18n.get("dialog.delete.phase.title"),
                I18n.get("dialog.delete.phase.header"),
                message);
    }

    public static Optional<ButtonType> pourSuppressionTache(Tache tache) {
        Objects.requireNonNull(tache, "La tâche à supprimer ne peut pas être nulle.");

        return afficherConfirmation(
                I18n.get("dialog.delete.task.title"),
                I18n.get("dialog.delete.task.header"),
                I18n.format("dialog.delete.task.message", tache.getTitre()));
    }

    public static boolean estConfirmee(Optional<ButtonType> reponse) {
        return reponse
                .map(bouton -> bouton.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                .orElse(false);
    }

    private static Optional<ButtonType> afficherConfirmation(
            String titre, String entete, String message) {

        Dialog<ButtonType> dialogue = new Dialog<>();
        dialogue.setTitle(titre);
        dialogue.setHeaderText(entete);

        Label contenu = new Label(message);
        contenu.setWrapText(true);
        contenu.getStyleClass().add("dialog-confirmation-message");
        dialogue.getDialogPane().setContent(contenu);
        dialogue.getDialogPane().setMinWidth(400);

        ButtonType supprimer = new ButtonType(I18n.get("dialog.delete.confirm_btn"), ButtonBar.ButtonData.OK_DONE);
        ButtonType annuler = new ButtonType(I18n.get("common.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogue.getDialogPane().getButtonTypes().setAll(supprimer, annuler);

        AppPreferences.applyTo(dialogue);
        Node deleteBtn = dialogue.getDialogPane().lookupButton(supprimer);
        if (deleteBtn != null) {
            deleteBtn.getStyleClass().add("btn-danger-ghost");
        }

        return dialogue.showAndWait();
    }
}
