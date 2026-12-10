package com.chantier.view.menus;

import com.chantier.model.Chantier;
import com.chantier.model.Phase;
import com.chantier.model.Tache;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;

import java.util.function.Consumer;

/**
 * Fabriques de menus contextuels dynamiques (itération 3, évolution 3).
 *
 * <p>Chaque méthode construit un {@link ContextMenu} adapté à la ligne visée,
 * en délégant les actions aux callbacks fournis par le contrôleur
 * (principe d'inversion de dépendances : la vue ne connaît ni les DAO,
 * ni la logique métier).</p>
 */
public final class MenusContextuels {

    private MenusContextuels() {
        // Classe utilitaire : non instanciable.
    }

    /**
     * Menu contextuel d'une ligne de chantier.
     *
     * @param chantier        le chantier de la ligne
     * @param onModifier      action « Modifier » (préremplit le formulaire)
     * @param onSupprimer     action « Supprimer » (dialogue de confirmation)
     * @param onGererPhases   action « Gérer les phases et tâches »
     * @param onConsulterFiche action « Consulter la fiche »
     * @return un menu contextuel prêt à installer sur la ligne
     */
    public static ContextMenu pourChantier(
            Chantier chantier,
            Consumer<Chantier> onModifier,
            Consumer<Chantier> onSupprimer,
            Consumer<Chantier> onGererPhases,
            Consumer<Chantier> onConsulterFiche) {

        ContextMenu menu = new ContextMenu();
        menu.getStyleClass().add("context-menu-chantier");

        MenuItem modifier = new MenuItem("Modifier");
        modifier.setOnAction(event -> onModifier.accept(chantier));

        MenuItem supprimer = new MenuItem("Supprimer");
        supprimer.getStyleClass().add("menu-item-danger");
        supprimer.setOnAction(event -> onSupprimer.accept(chantier));

        MenuItem gererPhases = new MenuItem("Gérer les phases et tâches");
        gererPhases.setOnAction(event -> onGererPhases.accept(chantier));

        MenuItem consulter = new MenuItem("Consulter la fiche");
        consulter.setOnAction(event -> onConsulterFiche.accept(chantier));

        menu.getItems().addAll(modifier, gererPhases, new SeparatorMenuItem(),
                consulter, new SeparatorMenuItem(), supprimer);
        return menu;
    }

    /**
     * Menu contextuel d'une ligne de tâche.
     *
     * @param tache          la tâche de la ligne
     * @param onModifier     action « Modifier » (charge dans le formulaire)
     * @param onSupprimer    action « Supprimer »
     * @param onHistorique   action « Historique d'avancement »
     * @param onConsulterFiche action « Consulter la fiche »
     * @return un menu contextuel prêt à installer sur la ligne
     */
    public static ContextMenu pourTache(
            Tache tache,
            Consumer<Tache> onModifier,
            Consumer<Tache> onSupprimer,
            Consumer<Tache> onHistorique,
            Consumer<Tache> onConsulterFiche) {

        ContextMenu menu = new ContextMenu();
        menu.getStyleClass().add("context-menu-tache");

        MenuItem modifier = new MenuItem("Modifier");
        modifier.setOnAction(event -> onModifier.accept(tache));

        MenuItem historique = new MenuItem("Historique d'avancement");
        historique.setOnAction(event -> onHistorique.accept(tache));

        MenuItem consulter = new MenuItem("Consulter la fiche");
        consulter.setOnAction(event -> onConsulterFiche.accept(tache));

        MenuItem supprimer = new MenuItem("Supprimer");
        supprimer.getStyleClass().add("menu-item-danger");
        supprimer.setOnAction(event -> onSupprimer.accept(tache));

        menu.getItems().addAll(modifier, historique, consulter,
                new SeparatorMenuItem(), supprimer);
        return menu;
    }

    /**
     * Menu contextuel d'une ligne de phase.
     *
     * @param phase       la phase de la ligne
     * @param onSupprimer action « Supprimer la phase » (dialogue de confirmation)
     * @return un menu contextuel prêt à installer sur la ligne
     */
    public static ContextMenu pourPhase(Phase phase, Consumer<Phase> onSupprimer) {
        ContextMenu menu = new ContextMenu();
        menu.getStyleClass().add("context-menu-phase");

        MenuItem supprimer = new MenuItem("Supprimer la phase");
        supprimer.getStyleClass().add("menu-item-danger");
        supprimer.setOnAction(event -> onSupprimer.accept(phase));

        menu.getItems().add(supprimer);
        return menu;
    }
}