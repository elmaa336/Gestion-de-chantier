package com.chantier.view.dialogs;

import com.chantier.model.Phase;
import com.chantier.model.Chantier;
import com.chantier.model.Tache;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;

import java.util.Objects;
import java.util.Optional;

/**
 * Dialogue de confirmation structuré pour les suppressions critiques
 * (itération 3, évolution 3).
 *
 * <p>Remplace les {@code Alert} basiques : il expose explicitement l'impact
 * réel de la suppression en cascade avant exécution, avec un bouton
 * visuellement distinctif pour l'action irréversible.</p>
 */
public final class DialogueConfirmationSuppression {

    private static final ButtonType ANNULER =
            new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
    private static final ButtonType SUPPRIMER =
            new ButtonType("Supprimer définitivement", ButtonBar.ButtonData.OK_DONE);

    private DialogueConfirmationSuppression() {
        // Classe utilitaire : non instanciable.
    }

    /**
     * Confirmation de suppression d'un chantier, en mentionnant l'impact
     * de la cascade sur ses phases et tâches.
     *
     * @param chantier      le chantier visé
     * @param nombrePhases  nombre de phases rattachées (impact cascade)
     * @param nombreTaches  nombre de tâches rattachées (impact cascade)
     * @return {@link ButtonType#OK} si l'utilisateur confirme, {@link Optional#empty()} sinon
     */
    public static Optional<ButtonType> pourSuppressionChantier(
            Chantier chantier, int nombrePhases, int nombreTaches) {
        Objects.requireNonNull(chantier, "Le chantier à supprimer ne peut pas être nul.");

        String message = """
                Le chantier « %s » sera définitivement supprimé.

                Impact de la suppression en cascade :
                • %d phase(s)
                • %d tâche(s) rattachée(s)

                Cette opération est irréversible.""".formatted(
                chantier.getNom(), nombrePhases, nombreTaches);

        return afficherConfirmation(
                "Supprimer le chantier",
                "Suppression en cascade",
                message);
    }

    /**
     * Confirmation de suppression d'une phase, en mentionnant ses tâches.
     *
     * @param phase         la phase visée
     * @param nombreTaches  nombre de tâches de la phase (impact cascade)
     * @return {@link ButtonType#OK} si l'utilisateur confirme, {@link Optional#empty()} sinon
     */
    public static Optional<ButtonType> pourSuppressionPhase(
            Phase phase, int nombreTaches) {
        Objects.requireNonNull(phase, "La phase à supprimer ne peut pas être nulle.");

        String message = """
                La phase « %s » sera définitivement supprimée.

                Impact de la suppression en cascade :
                • %d tâche(s) rattachée(s)

                Cette opération est irréversible.""".formatted(
                phase.getNom(), nombreTaches);

        return afficherConfirmation(
                "Supprimer la phase",
                "Suppression en cascade",
                message);
    }

    /**
     * Confirmation de suppression d'une tâche (simple).
     *
     * @param tache la tâche visée
     * @return {@link ButtonType#OK} si l'utilisateur confirme, {@link Optional#empty()} sinon
     */
    public static Optional<ButtonType> pourSuppressionTache(Tache tache) {
        Objects.requireNonNull(tache, "La tâche à supprimer ne peut pas être nulle.");

        return afficherConfirmation(
                "Supprimer la tâche",
                "Suppression",
                "La tâche « " + tache.getTitre() + " » sera définitivement supprimée.\n"
                        + "Cette opération est irréversible.");
    }

    public static boolean estConfirmee(Optional<ButtonType> reponse) {
        return reponse
                .map(bouton -> bouton.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                .orElse(false);
    }

    /** Met en scène la boîte de dialogue de confirmation et retourne le choix. */
    private static Optional<ButtonType> afficherConfirmation(
            String titre, String entete, String message) {

        Dialog<ButtonType> dialogue = new Dialog<>();
        dialogue.setTitle(titre);
        dialogue.setHeaderText(entete);

        // Contenu textuel multi-lignes, en conserve les retours à la ligne.
        Label contenu = new Label(message);
        contenu.setWrapText(true);
        contenu.getStyleClass().add("dialog-confirmation-message");
        dialogue.getDialogPane().setContent(contenu);
        dialogue.getDialogPane().setMinWidth(400);

        dialogue.getDialogPane().getButtonTypes().setAll(SUPPRIMER, ANNULER);

        return dialogue.showAndWait();
    }
}