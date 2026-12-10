package com.chantier.view.chart;

import com.chantier.service.dto.AvancementParChantier;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Tooltip;

import java.util.List;

/**
 * Fabrique du BarChart du tableau de bord (itération 3).
 * Une barre par chantier actif : hauteur = taux d'avancement à deux niveaux
 * (0 à 100 %), couleur et infobulle fonction du seuil d'avancement.
 */
public final class BarreAvancementChantiers {

    private BarreAvancementChantiers() {
        // Classe utilitaire : non instanciable.
    }

    /**
     * Construit un BarChart configuré à partir des statistiques fournies.
     *
     * @param donnees avancement par chantier actif, possiblement vide
     * @return un graphique prêt à afficher
     */
    public static BarChart<String, Number> construire(List<AvancementParChantier> donnees) {
        CategoryAxis axeChantiers = new CategoryAxis();
        axeChantiers.setLabel("Chantier actif");

        NumberAxis axeTaux = new NumberAxis();
        axeTaux.setLabel("Taux d'avancement (%)");
        axeTaux.setForceZeroInRange(false);
        axeTaux.setAutoRanging(false);
        axeTaux.setLowerBound(0);
        axeTaux.setUpperBound(100);

        BarChart<String, Number> graphique = new BarChart<>(axeChantiers, axeTaux);
        graphique.setAnimated(true);
        graphique.setLegendVisible(false);
        graphique.setCategoryGap(28);
        graphique.setBarGap(8);
        graphique.setPrefHeight(300);
        graphique.setMinHeight(240);
        graphique.getStyleClass().add("chart-avancement");

        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        serie.setName("Avancement (%)");

        for (AvancementParChantier donnee : donnees) {
            XYChart.Data<String, Number> barre =
                    new XYChart.Data<>(donnee.nomChantier(), donnee.tauxAvancement());
            preparerBarre(barre, donnee);
            serie.getData().add(barre);
        }

        graphique.getData().add(serie);
        return graphique;
    }

    /**
     * Attache à une barre son infobulle descriptive et sa couleur selon le seuil
     * d'avancement. Le nœud graphique n'existe qu'après le rendu du graphique :
     * d'où l'écouteur sur la propriété « node ». Le marqueur « UserData » évite
     * toute double installation lors des rafraîchissements successifs.
     */
    private static void preparerBarre(XYChart.Data<String, Number> barre,
                                      AvancementParChantier donnee) {
        barre.nodeProperty().addListener((observable, ancienNoeud, nouveauNoeud) -> {
            if (nouveauNoeud == null || Boolean.TRUE.equals(nouveauNoeud.getUserData())) {
                return;
            }
            nouveauNoeud.setUserData(Boolean.TRUE);
            nouveauNoeud.setStyle("-fx-bar-fill: " + couleurPour(donnee.tauxAvancement()) + ";");
            Tooltip.install(nouveauNoeud, new Tooltip(
                    donnee.nomChantier()
                            + "\nAvancement : " + donnee.tauxAvancement() + " %"
                            + "\n(" + mentionPour(donnee.tauxAvancement()) + ")"));
        });
    }

    /** Code couleur : ambre sous 30 %, bleu entre 30 et 70 %, vert au-delà. */
    private static String couleurPour(int taux) {
        if (taux < 30) {
            return "#F59E0B";
        }
        return taux <= 70 ? "#3B82F6" : "#10B981";
    }

    /** Mention qualitative affichée dans l'infobulle selon le seuil. */
    private static String mentionPour(int taux) {
        if (taux < 30) {
            return "Démarrage récent";
        }
        return taux <= 70 ? "En progression" : "Phase finale";
    }
}