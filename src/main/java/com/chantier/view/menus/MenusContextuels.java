package com.chantier.view.menus;

import com.chantier.model.Chantier;
import com.chantier.model.Phase;
import com.chantier.model.Tache;
import com.chantier.util.AppPreferences;
import com.chantier.util.I18n;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;

import java.util.function.Consumer;

public final class MenusContextuels {

    private MenusContextuels() {
    }

    public static ContextMenu pourChantier(
            Chantier chantier,
            Consumer<Chantier> onModifier,
            Consumer<Chantier> onSupprimer,
            Consumer<Chantier> onGererPhases,
            Consumer<Chantier> onConsulterFiche) {

        ContextMenu menu = new ContextMenu();
        menu.getStyleClass().add("context-menu-chantier");
        AppPreferences.applyTo(menu);

        MenuItem modifier = new MenuItem(I18n.get("menu.chantier.edit"));
        modifier.setOnAction(event -> onModifier.accept(chantier));

        MenuItem supprimer = new MenuItem(I18n.get("menu.chantier.delete"));
        supprimer.getStyleClass().add("menu-item-danger");
        supprimer.setOnAction(event -> onSupprimer.accept(chantier));

        MenuItem gererPhases = new MenuItem(I18n.get("menu.chantier.phases"));
        gererPhases.setOnAction(event -> onGererPhases.accept(chantier));

        MenuItem consulter = new MenuItem(I18n.get("menu.chantier.view"));
        consulter.setOnAction(event -> onConsulterFiche.accept(chantier));

        menu.getItems().addAll(modifier, gererPhases, new SeparatorMenuItem(),
                consulter, new SeparatorMenuItem(), supprimer);
        return menu;
    }

    public static ContextMenu pourTache(
            Tache tache,
            Consumer<Tache> onModifier,
            Consumer<Tache> onSupprimer,
            Consumer<Tache> onHistorique,
            Consumer<Tache> onConsulterFiche) {

        ContextMenu menu = new ContextMenu();
        menu.getStyleClass().add("context-menu-tache");
        AppPreferences.applyTo(menu);

        MenuItem modifier = new MenuItem(I18n.get("menu.tache.edit"));
        modifier.setOnAction(event -> onModifier.accept(tache));

        MenuItem historique = new MenuItem(I18n.get("menu.tache.history"));
        historique.setOnAction(event -> onHistorique.accept(tache));

        MenuItem consulter = new MenuItem(I18n.get("menu.tache.view"));
        consulter.setOnAction(event -> onConsulterFiche.accept(tache));

        MenuItem supprimer = new MenuItem(I18n.get("menu.tache.delete"));
        supprimer.getStyleClass().add("menu-item-danger");
        supprimer.setOnAction(event -> onSupprimer.accept(tache));

        menu.getItems().addAll(modifier, historique, consulter,
                new SeparatorMenuItem(), supprimer);
        return menu;
    }

    public static ContextMenu pourPhase(Phase phase, Consumer<Phase> onSupprimer) {
        ContextMenu menu = new ContextMenu();
        menu.getStyleClass().add("context-menu-phase");
        AppPreferences.applyTo(menu);

        MenuItem supprimer = new MenuItem(I18n.get("menu.phase.delete"));
        supprimer.getStyleClass().add("menu-item-danger");
        supprimer.setOnAction(event -> onSupprimer.accept(phase));

        menu.getItems().add(supprimer);
        return menu;
    }
}
