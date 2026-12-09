package com.chantier.model.filtre;

import java.time.LocalDate;

/**
 * Critères de filtrage multicritères d'une tâche (itération 3, évolution 2).
 *
 * <p>Value object immuable, même principe que {@link CriteresFiltrageChantier} :
 * chaque critère est optionnel, un critère nul est neutre.</p>
 *
 * @param texte             recherche libre sur le titre ou le responsable
 * @param statut            statut attendu ; accepte la valeur virtuelle « En retard »
 * @param dateDebutFiltre   borne inférieure de la plage de dates (inclusive)
 * @param dateFinFiltre     borne supérieure de la plage de dates (inclusive)
 * @param avancementMin     seuil minimal d'avancement en % (nul = neutre)
 * @param avancementMax     seuil maximal d'avancement en % (nul = neutre)
 */
public record CriteresFiltrageTache(
        String texte,
        String statut,
        LocalDate dateDebutFiltre,
        LocalDate dateFinFiltre,
        Integer avancementMin,
        Integer avancementMax
) {

    /** Valeur virtuelle de statut : tâche dont l'échéance est dépassée. */
    public static final String STATUT_EN_RETARD = "En retard";

    /** Construit un jeu de critères entièrement neutre (aucun filtre actif). */
    public static CriteresFiltrageTache neutre() {
        return new CriteresFiltrageTache(null, "Tous", null, null, null, null);
    }

    public CriteresFiltrageTache {
        texte = (texte == null || texte.isBlank()) ? null : texte.trim();
        statut = (statut == null || statut.isBlank() || "Tous".equals(statut.trim()))
                ? null
                : statut.trim();
    }

    /** Indique si au moins un critère de filtrage est actif. */
    public boolean estActif() {
        return texte != null || statut != null
                || dateDebutFiltre != null || dateFinFiltre != null
                || avancementMin != null || avancementMax != null;
    }
}