package com.chantier.view.dialogs;

import com.chantier.model.Chantier;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

/**
 * Fiche détaillée en lecture seule d'un chantier (itération 3, évolution 3).
 *
 * <p>Boîte de dialogue JavaFX structurée ({@link Dialog}) présentant les
 * informations essentielles du chantier dans une grille lisible : identité,
 * planning, budget et avancement. Destinée à remplacer les alertes basiques
 * pour la consultation.</p>
 */
public final class DialogueFicheChantier {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private DialogueFicheChantier() {
        // Classe utilitaire : non instanciable.
    }

    /**
     * Ouvre la fiche détaillée du chantier fourni.
     *
     * @param chantier le chantier à présenter (non nul)
     */
    public static void afficher(Chantier chantier) {
        Objects.requireNonNull(chantier, "Le chantier à consulter ne peut pas être nul.");

        Dialog<ButtonType> dialogue = new Dialog<>();
        dialogue.setTitle("Fiche chantier");
        dialogue.setHeaderText(chantier.getNom());

        ButtonType fermer = new ButtonType("Fermer", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogue.getDialogPane().getButtonTypes().setAll(fermer);

        GridPane grille = construireGrille(chantier);
        VBox contenu = new VBox(grille);
        contenu.setPadding(new Insets(16));
        dialogue.getDialogPane().setContent(contenu);
        dialogue.getDialogPane().setMinWidth(420);

        dialogue.showAndWait();
    }

    /** Construit la grille clé/valeur de la fiche. */
    private static GridPane construireGrille(Chantier chantier) {
        GridPane grille = new GridPane();
        grille.setHgap(18);
        grille.setVgap(10);

        int ligne = 0;
        ligne = ajouterLigne(grille, ligne, "Client",
                texteOuTiret(chantier.getClient()));
        ligne = ajouterLigne(grille, ligne, "Adresse",
                texteOuTiret(chantier.getAdresse()));
        ligne = ajouterLigne(grille, ligne, "État",
                texteOuTiret(chantier.getEtat()));
        ligne = ajouterLigne(grille, ligne, "Budget prévisionnel",
                formaterBudget(chantier.getBudgetPrevisionnel()));
        ligne = ajouterLigne(grille, ligne, "Date de début",
                formaterDate(chantier.getDateDebut()));
        ligne = ajouterLigne(grille, ligne, "Date de fin prévue",
                formaterDate(chantier.getDateFinPrevue()));

        grille.add(new Separator(), 0, ++ligne, 2, 1);

        Label avancementLabel = new Label(chantier.getAvancement() + " %");
        avancementLabel.setStyle("-fx-font-size:16px;-fx-font-weight:bold;");
        grille.add(libelle("Avancement"), 0, ++ligne);
        grille.add(avancementLabel, 1, ligne);

        return grille;
    }

    /** Ajoute une ligne clé/valeur et retourne le numéro de la ligne suivante. */
    private static int ajouterLigne(GridPane grille, int ligne, String cle, String valeur) {
        grille.add(libelle(cle), 0, ligne);
        grille.add(new Label(valeur), 1, ligne);
        return ligne + 1;
    }

    /** Fabrique un libellé de clé avec style discret. */
    private static Label libelle(String texte) {
        Label label = new Label(texte);
        label.setStyle("-fx-text-fill:#64748B;-fx-font-weight:bold;");
        return label;
    }

    /** Retourne la valeur ou un tiret cadratin si absente/vide. */
    private static String texteOuTiret(String valeur) {
        return (valeur == null || valeur.isBlank()) ? "—" : valeur;
    }

    /** Formate une date au format français ou retourne un tiret. */
    private static String formaterDate(java.time.LocalDate date) {
        return date == null ? "—" : date.format(DATE_FMT);
    }

    /** Formate un budget en dirham avec deux décimales. */
    private static String formaterBudget(BigDecimal budget) {
        BigDecimal valeur = budget != null ? budget : BigDecimal.ZERO;
        return String.format(Locale.FRANCE, "%,.2f DH", valeur);
    }
}