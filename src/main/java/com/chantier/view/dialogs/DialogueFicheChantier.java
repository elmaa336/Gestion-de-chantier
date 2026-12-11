package com.chantier.view.dialogs;

import com.chantier.model.Chantier;
import com.chantier.util.AppPreferences;
import com.chantier.util.I18n;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.Objects;

public final class DialogueFicheChantier {

    private DialogueFicheChantier() {
    }

    public static void afficher(Chantier chantier) {
        Objects.requireNonNull(chantier, "Le chantier à consulter ne peut pas être nul.");

        Dialog<ButtonType> dialogue = new Dialog<>();
        dialogue.setTitle(I18n.get("dialog.chantier.title"));
        dialogue.setHeaderText(chantier.getNom());

        ButtonType fermer = new ButtonType(I18n.get("common.close"), ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogue.getDialogPane().getButtonTypes().setAll(fermer);

        GridPane grille = construireGrille(chantier);
        VBox contenu = new VBox(grille);
        contenu.setPadding(new Insets(16));
        dialogue.getDialogPane().setContent(contenu);
        dialogue.getDialogPane().setMinWidth(420);
        AppPreferences.applyTo(dialogue);
        if (dialogue.getDialogPane().lookupButton(fermer) instanceof Button closeBtn) {
            closeBtn.getStyleClass().add("btn-secondary");
        }

        dialogue.showAndWait();
    }

    private static GridPane construireGrille(Chantier chantier) {
        GridPane grille = new GridPane();
        grille.setHgap(18);
        grille.setVgap(10);

        int ligne = 0;
        ligne = ajouterLigne(grille, ligne, I18n.get("dialog.chantier.client"),
                texteOuTiret(chantier.getClient()));
        ligne = ajouterLigne(grille, ligne, I18n.get("dialog.chantier.address"),
                texteOuTiret(chantier.getAdresse()));
        ligne = ajouterLigne(grille, ligne, I18n.get("dialog.chantier.status"),
                chantier.getEtat() == null ? "—" : I18n.translateStatus(chantier.getEtat()));
        ligne = ajouterLigne(grille, ligne, I18n.get("dialog.chantier.budget"),
                formaterBudget(chantier.getBudgetPrevisionnel()));
        ligne = ajouterLigne(grille, ligne, I18n.get("dialog.chantier.start"),
                I18n.formatDate(chantier.getDateDebut()));
        ligne = ajouterLigne(grille, ligne, I18n.get("dialog.chantier.end"),
                I18n.formatDate(chantier.getDateFinPrevue()));

        grille.add(new Separator(), 0, ++ligne, 2, 1);

        Label avancementLabel = new Label(chantier.getAvancement() + " %");
        avancementLabel.getStyleClass().add("dialog-highlight-value");
        grille.add(libelle(I18n.get("dialog.chantier.progress")), 0, ++ligne);
        grille.add(avancementLabel, 1, ligne);

        return grille;
    }

    private static int ajouterLigne(GridPane grille, int ligne, String cle, String valeur) {
        grille.add(libelle(cle), 0, ligne);
        grille.add(new Label(valeur), 1, ligne);
        return ligne + 1;
    }

    private static Label libelle(String texte) {
        Label label = new Label(texte);
        label.getStyleClass().add("dialog-field-key");
        return label;
    }

    private static String texteOuTiret(String valeur) {
        return (valeur == null || valeur.isBlank()) ? "—" : valeur;
    }

    private static String formaterBudget(BigDecimal budget) {
        BigDecimal valeur = budget != null ? budget : BigDecimal.ZERO;
        return I18n.formatDecimalMoney(valeur);
    }
}
