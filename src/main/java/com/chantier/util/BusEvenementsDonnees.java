package com.chantier.util;

import javafx.application.Platform;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Bus d'événements léger (pattern observateur, sans dépendance externe).
 * Notifié après toute modification des données métier (chantiers, phases, tâches,
 * stock, dépenses, pointages), afin que les abonnés (tableau de bord, badge d'alertes)
 * se rafraîchissent en temps réel.
 *
 * <p>Les notifications sont automatiquement dispatchées sur le thread JavaFX lorsqu'elles
 * sont émises depuis un thread de fond, tout en restant compatibles avec les tests unitaires
 * sans toolkit JavaFX démarré.</p>
 */
public final class BusEvenementsDonnees {

    /** Nature de la donnée modifiée. */
    public enum TypeEvenement {
        /** Un chantier a été créé, modifié ou supprimé. */
        CHANTIER,
        /** Une phase a été créée, modifiée ou supprimée. */
        PHASE,
        /** Une tâche a été créée, modifiée ou supprimée. */
        TACHE,
        /** L'avancement d'une tâche a été mis à jour (historique inclus). */
        AVANCEMENT,
        /** Un mouvement de stock a modifié les niveaux de matériaux. */
        STOCK,
        /** Une dépense a été ajoutée, modifiée ou supprimée. */
        DEPENSE,
        /** Un pointage a été enregistré ou modifié. */
        POINTAGE
    }

    private static BusEvenementsDonnees instance;

    private final List<Consumer<TypeEvenement>> abonnes = new CopyOnWriteArrayList<>();

    private BusEvenementsDonnees() {
    }

    /** Retourne l'instance unique du bus (singleton paresseux). */
    public static synchronized BusEvenementsDonnees getInstance() {
        if (instance == null) {
            instance = new BusEvenementsDonnees();
        }
        return instance;
    }

    /** Enregistre un écouteur (sans doublon) notifié après chaque événement de données. */
    public void abonner(Consumer<TypeEvenement> ecouteur) {
        if (ecouteur != null && !abonnes.contains(ecouteur)) {
            abonnes.add(ecouteur);
        }
    }

    /** Retire un écouteur enregistré précédemment. */
    public void desabonner(Consumer<TypeEvenement> ecouteur) {
        if (ecouteur != null) {
            abonnes.remove(ecouteur);
        }
    }

    /** Nombre d'abonnés actuellement actifs (utile pour le diagnostic et les tests). */
    public int nombreAbonnes() {
        return abonnes.size();
    }

    /**
     * Notifie tous les abonnés. Un écouteur défaillant est simplement ignoré
     * afin de ne jamais bloquer l'opération métier à l'origine de l'événement.
     */
    public void notifier(TypeEvenement type) {
        if (type == null || abonnes.isEmpty()) {
            return;
        }
        Runnable dispatch = () -> {
            for (Consumer<TypeEvenement> ecouteur : abonnes) {
                try {
                    ecouteur.accept(type);
                } catch (RuntimeException exception) {
                    System.err.println(
                            "Écouteur d'événement de données ignoré : " + exception.getMessage());
                }
            }
        };

        try {
            if (Platform.isFxApplicationThread()) {
                dispatch.run();
            } else {
                Platform.runLater(dispatch);
            }
        } catch (IllegalStateException toolkitNotInitialized) {
            // Environnement de test unitaire sans toolkit JavaFX démarré.
            dispatch.run();
        }
    }
}
