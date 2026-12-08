package com.chantier.service;

import com.chantier.model.Chantier;
import com.chantier.model.Tache;
import com.chantier.model.filtre.CriteresFiltrageChantier;
import com.chantier.model.filtre.CriteresFiltrageTache;

import java.time.LocalDate;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Prédicats de filtrage multicritères purs (itération 3, évolution 2).
 *
 * <p>Aucune dépendance JavaFX ni SQL : les prédicats retournés sont destinés
 * à {@code FilteredList.setPredicate(...)} et sont directement testables
 * avec JUnit 5.</p>
 *
 * <p>Règles communes :</p>
 * <ul>
 *   <li>recherche textuelle insensible à la casse ;</li>
 *   <li>plage de dates = <b>recouvrement d'intervalles</b> : la période
 *       [dateDebut, dateFinPrevue] de l'entité chevauche la plage choisie.
 *       Une entité sans aucune date est exclue dès qu'une plage est active ;
 *       une seule borne se réduit à cette date ;</li>
 *   <li>seuils d'avancement min/max inclusifs.</li>
 * </ul>
 */
public final class FiltresMetier {

    private FiltresMetier() {
        // Classe utilitaire : non instanciable.
    }

    /** Construit le prédicat combiné de filtrage des chantiers. */
    public static Predicate<Chantier> predicatChantier(CriteresFiltrageChantier criteres) {
        CriteresFiltrageChantier c = criteres == null
                ? CriteresFiltrageChantier.neutre()
                : criteres;
        return chantier -> texteCorrespond(c.texte(),
                        chantier.getNom(), chantier.getClient(), chantier.getAdresse())
                && etatCorrespond(c.etat(), chantier.getEtat())
                && plagesRecouvrent(c.dateDebutFiltre(), c.dateFinFiltre(),
                        chantier.getDateDebut(), chantier.getDateFinPrevue())
                && avancementDansPlage(c.avancementMin(), c.avancementMax(),
                        chantier.getAvancement());
    }

    /** Construit le prédicat combiné de filtrage des tâches. */
    public static Predicate<Tache> predicatTache(CriteresFiltrageTache criteres) {
        CriteresFiltrageTache c = criteres == null ? CriteresFiltrageTache.neutre() : criteres;
        return tache -> texteCorrespond(c.texte(), tache.getTitre(), tache.getNomResponsable())
                && statutTacheCorrespond(c.statut(), tache)
                && plagesRecouvrent(c.dateDebutFiltre(), c.dateFinFiltre(),
                        tache.getDateDebut(), tache.getDateFinPrevue())
                && avancementDansPlage(c.avancementMin(), c.avancementMax(), tache.getAvancement());
    }

    /** Vrai si aucun texte n'est requis ou si l'un des champs contient la recherche. */
    private static boolean texteCorrespond(String recherche, String... champs) {
        if (recherche == null) {
            return true;
        }
        String needles = recherche.toLowerCase(Locale.ROOT);
        for (String champ : champs) {
            if (champ != null && champ.toLowerCase(Locale.ROOT).contains(needles)) {
                return true;
            }
        }
        return false;
    }

    /** Compare l'état du chantier, insensible à la casse et aux espaces superflus. */
    private static boolean etatCorrespond(String etatFiltre, String etatChantier) {
        return etatFiltre == null
                || (etatChantier != null && etatFiltre.equalsIgnoreCase(etatChantier.trim()));
    }

    /**
     * Statut d'une tâche : la valeur virtuelle « En retard » s'appuie sur
     * {@link Tache#estEnRetard()}, sinon comparaison insensible à la casse.
     */
    private static boolean statutTacheCorrespond(String statutFiltre, Tache tache) {
        if (statutFiltre == null) {
            return true;
        }
        if (CriteresFiltrageTache.STATUT_EN_RETARD.equalsIgnoreCase(statutFiltre)) {
            return tache.estEnRetard();
        }
        return tache.getStatut() != null
                && tache.getStatut().equalsIgnoreCase(statutFiltre.trim());
    }

    /**
     * Recouvrement d'intervalles entre la période de l'entité et la plage filtre.
     * <ul>
     *   <li>plage de filtre vide → critère neutre (tout passe) ;</li>
     *   <li>entité sans aucune date → exclue (elle ne peut pas chevaucher) ;</li>
     *   <li>une seule borne d'entité → la période se réduit à cette date ;</li>
     *   <li>bords de plage absents → traités comme infini dans ce sens.</li>
     * </ul>
     */
    static boolean plagesRecouvrent(
            LocalDate filtreDebut, LocalDate filtreFin,
            LocalDate entiteDebut, LocalDate entiteFin
    ) {
        if (filtreDebut == null && filtreFin == null) {
            return true; // plage vide : critère neutre
        }
        if (entiteDebut == null && entiteFin == null) {
            return false; // entité sans date : exclue par toute plage active
        }

        // Période de l'entité : une borne absente se réduit à l'autre.
        LocalDate debut = entiteDebut != null ? entiteDebut : entiteFin;
        LocalDate fin = entiteFin != null ? entiteFin : entiteDebut;

        LocalDate borneBasse = filtreDebut != null ? filtreDebut : LocalDate.MIN;
        LocalDate borneHaute = filtreFin != null ? filtreFin : LocalDate.MAX;

        return !debut.isAfter(borneHaute) && !fin.isBefore(borneBasse);
    }

    /** Vrai si l'avancement est dans la borne min/max fournie (bornes inclusives). */
    static boolean avancementDansPlage(Integer min, Integer max, int avancement) {
        return (min == null || avancement >= min) && (max == null || avancement <= max);
    }
}