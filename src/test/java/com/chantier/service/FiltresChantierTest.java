package com.chantier.service;

import com.chantier.model.Chantier;
import com.chantier.model.filtre.CriteresFiltrageChantier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests unitaires purs du filtrage multicritères des chantiers
 * ({@link FiltresMetier#predicatChantier}, itération 3, évolution 4).
 */
class FiltresChantierTest {

    @Test
    @DisplayName("Des critères neutres laissent passer tous les chantiers")
    void criteresNeutres() {
        Predicate<Chantier> filtre = FiltresMetier.predicatChantier(
                CriteresFiltrageChantier.neutre());
        assertTrue(filtre.test(chantier("Villa", "Client A", "En cours",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), 40, null)));
        assertTrue(filtre.test(chantier("Réhabilitation", null, "Terminé",
                null, null, 100, null)));
    }

    @Test
    @DisplayName("La recherche texte porte sur le nom, le client et l'adresse")
    void rechercheTextuelle() {
        Predicate<Chantier> parNom = FiltresMetier.predicatChantier(
                new CriteresFiltrageChantier("villa", null, null, null, null, null));
        assertTrue(parNom.test(chantier("Résidence La Villa", "X", "En cours",
                null, null, 0, null)));

        Predicate<Chantier> parClient = FiltresMetier.predicatChantier(
                new CriteresFiltrageChantier("ATLAS", null, null, null, null, null));
        assertTrue(parClient.test(chantier("Villa", "Client Atlas SARL", "En cours",
                null, null, 0, null)));

        Predicate<Chantier> parAdresse = FiltresMetier.predicatChantier(
                new CriteresFiltrageChantier("taroudant", null, null, null, null, null));
        assertTrue(parAdresse.test(chantier("Villa", "X", "En cours",
                null, null, 0, "Taroudant")));

        assertFalse(parNom.test(chantier("Réhabilitation", "X", "En cours",
                null, null, 0, null)));
    }

    @Test
    @DisplayName("Le filtre d'état compare insensiblement à la casse")
    void filtreEtat() {
        Predicate<Chantier> filtre = FiltresMetier.predicatChantier(
                new CriteresFiltrageChantier(null, "en cours", null, null, null, null));
        assertTrue(filtre.test(chantier("A", "X", "En cours", null, null, 0, null)));
        assertFalse(filtre.test(chantier("B", "X", "Planifié", null, null, 0, null)));
    }

    @Test
    @DisplayName("La plage de dates utilise le recouvrement d'intervalles")
    void recouvrementDePlage() {
        // Chantier du 01/06 au 30/06 ; plage du 15/06 au 15/07 → chevauchement.
        Predicate<Chantier> filtre = FiltresMetier.predicatChantier(
                new CriteresFiltrageChantier(null, null,
                        LocalDate.of(2026, 6, 15), LocalDate.of(2026, 7, 15),
                        null, null));
        assertTrue(filtre.test(chantier("A", "X", "En cours",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30), 0, null)));

        // Chantier du 01/08 au 31/08 ; même plage → aucun chevauchement.
        assertFalse(filtre.test(chantier("B", "X", "En cours",
                LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31), 0, null)));

        // Une borne de plage absente ne restreint que de ce côté.
        Predicate<Chantier> depuis = FiltresMetier.predicatChantier(
                new CriteresFiltrageChantier(null, null,
                        LocalDate.of(2026, 7, 1), null, null, null));
        assertTrue(depuis.test(chantier("B", "X", "En cours",
                LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31), 0, null)));
        assertFalse(depuis.test(chantier("C", "X", "En cours",
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31), 0, null)));
    }

    @Test
    @DisplayName("Une entité sans aucune date n'est conservée que par une plage vide")
    void entiteSansDate() {
        Predicate<Chantier> filtre = FiltresMetier.predicatChantier(
                new CriteresFiltrageChantier(null, null,
                        LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                        null, null));
        assertFalse(filtre.test(chantier("A", "X", "En cours", null, null, 0, null)));
    }

    @Test
    @DisplayName("Les seuils d'avancement min et max sont inclusifs")
    void seuilsAvancement() {
        Predicate<Chantier> entre20Et50 = FiltresMetier.predicatChantier(
                new CriteresFiltrageChantier(null, null, null, null, 20, 50));
        assertTrue(entre20Et50.test(chantierAvancement(20)));
        assertTrue(entre20Et50.test(chantierAvancement(50)));
        assertFalse(entre20Et50.test(chantierAvancement(19)));
        assertFalse(entre20Et50.test(chantierAvancement(51)));
    }

    @Test
    @DisplayName("Les critères se combinent simultanément (ET logique)")
    void combinaisonSimultanee() {
        Predicate<Chantier> filtre = FiltresMetier.predicatChantier(
                new CriteresFiltrageChantier("villa", "En cours",
                        LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                        30, 70));
        assertTrue(filtre.test(chantier("Villa test", "X", "En cours",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 9, 1), 45, null)));
        // Même chantier mais avancement hors seuil → exclu.
        assertFalse(filtre.test(chantier("Villa test", "X", "En cours",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 9, 1), 90, null)));
    }

    /** Fabrique un chantier complet avec avancement positionné. */
    private static Chantier chantier(String nom, String client, String etat,
                                     LocalDate debut, LocalDate fin, int avancement,
                                     String adresse) {
        Chantier chantier = new Chantier(1, nom, client, adresse,
                BigDecimal.ZERO, etat, debut, fin, null, null);
        chantier.setAvancement(avancement);
        return chantier;
    }

    /** Fabrique un chantier minimal avec seulement l'avancement. */
    private static Chantier chantierAvancement(int avancement) {
        Chantier chantier = new Chantier();
        chantier.setAvancement(avancement);
        return chantier;
    }
}