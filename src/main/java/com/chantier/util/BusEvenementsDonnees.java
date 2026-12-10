package com.chantier.util;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Bus d'événements léger (pattern observateur, sans dépendance externe).
 * Notifié après toute modification des données de chantiers, phases ou tâches,
 * afin que les abonnés (graphiques du tableau de bord) se rafraîchissent en temps réel.
 *
 * <p>Les notifications sont émises par le thread qui a effectué la modification
 * (generalement le thread d'application JavaFX) : les abonnés peuvent donc
 * mettre à jour l'interface directement.</p>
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
        AVANCEMENT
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

    /** Enregistre un écouteur notifié après chaque événement de données. */
    public void abonner(Consumer<TypeEvenement> ecouteur) {
        if (ecouteur != null) {
            abonnes.add(ecouteur);
        }
    }

    /** Retire un écouteur enregistré précédemment. */
    public void desabonner(Consumer<TypeEvenement> ecouteur) {
        abonnes.remove(ecouteur);
    }

    /**
     * Notifie tous les abonnés. Un écouteur défaillant est simplement ignoré
     * afin de ne jamais bloquer l'opération métier à l'origine de l'événement.
     */
    public void notifier(TypeEvenement type) {
        for (Consumer<TypeEvenement> ecouteur : abonnes) {
            try {
                ecouteur.accept(type);
            } catch (RuntimeException exception) {
                System.err.println(
                        "Écouteur d'événement de données ignoré : " + exception.getMessage());
            }
        }
    }
}