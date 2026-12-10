package com.chantier.model.filtre;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Critères de filtrage multicritères d'un chantier (itération 3, évolution 2).
 *
 * <p>Value object immuable : chaque critère est optionnel. Un critère nul ou
 * vide est considéré comme « neutre » et n'exclut aucun chantier.</p>
 *
 * @param texte          recherche libre sur le nom, le client ou l'adresse
 * @param etat           état exact attendu (« Tous » ou nul = neutre)
 * @param dateDebutFiltre borne inférieure de la plage de dates (inclusive, neutre si nulle)
 * @param dateFinFiltre  borne supérieure de la plage de dates (inclusive, neutre si nulle)
 * @param avancementMin  seuil minimal d'avancement en % (0 à 100, nul = neutre)
 * @param avancementMax  seuil maximal d'avancement en % (0 à 100, nul = neutre)
 */
public record CriteresFiltrageChantier(
        String texte,
        String etat,
        LocalDate dateDebutFiltre,
        LocalDate dateFinFiltre,
        Integer avancementMin,
        Integer avancementMax
) {

    /** Construit un jeu de critères entièrement neutre (aucun filtre actif). */
    public static CriteresFiltrageChantier neutre() {
        return new CriteresFiltrageChantier(null, "Tous", null, null, null, null);
    }

    public CriteresFiltrageChantier {
        // Normalisation du texte : trim et nullisation si vide.
        texte = (texte == null || texte.isBlank()) ? null : texte.trim();
        // Normalisation de l'état : « Tous » ou vide deviennent neutres.
        etat = (etat == null || etat.isBlank() || "Tous".equals(etat.trim()))
                ? null
                : etat.trim();
    }

    /** Indique si au moins un critère de filtrage est actif. */
    public boolean estActif() {
        return texte != null || etat != null
                || dateDebutFiltre != null || dateFinFiltre != null
                || avancementMin != null || avancementMax != null;
    }
}