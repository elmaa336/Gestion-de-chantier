package com.chantier.stock;

import com.chantier.stock.model.Depense;
import com.chantier.stock.model.Materiau;
import com.chantier.stock.model.Materiel;
import com.chantier.stock.service.FiltresStock;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class FiltresStockTest {
    private final Materiau ciment = new Materiau(1, "Ciment", "sac", new BigDecimal("9"),
            new BigDecimal("20"), new BigDecimal("75"));
    private final Materiau beton = new Materiau(2, "Béton", "m3", new BigDecimal("100"),
            new BigDecimal("20"), new BigDecimal("250"));
    private final Materiel grue = new Materiel(1, "Grue mobile", "GR-1", "Bon état", true);
    private final Materiel pelle = new Materiel(2, "Pelle", "PL-2", "En maintenance", false);
    private final Depense facture = new Depense(11, 3, 4, null, 1, "Transport béton",
            new BigDecimal("1750"), LocalDate.of(2026, 12, 5), "FAC-11");

    @Test void rechercheSansAccents() {
        assertTrue(FiltresStock.materiaux("beton", null, null).test(beton));
        assertTrue(FiltresStock.materiaux("BÉTON", null, null).test(beton));
    }

    @Test void combinaisonTexteUniteEtStockFaible() {
        assertTrue(FiltresStock.materiaux("CIMENT", "sac", "Stock faible").test(ciment));
        assertFalse(FiltresStock.materiaux("CIMENT", "m3", "Stock faible").test(ciment));
        assertFalse(FiltresStock.materiaux("CIMENT", "sac", "Stock normal").test(ciment));
    }

    @Test void filtresStockVidesAffichentTout() {
        assertTrue(FiltresStock.materiaux("", "Toutes les unités", "Tous les stocks").test(ciment));
        assertTrue(FiltresStock.materiaux("", "Toutes les unités", "Tous les stocks").test(beton));
    }

    @Test void rechercheMaterielParReferenceEtDisponibilite() {
        assertTrue(FiltresStock.materiels("gr-1", "Disponibles").test(grue));
        assertFalse(FiltresStock.materiels("gr-1", "Indisponibles").test(grue));
        assertTrue(FiltresStock.materiels("maintenance", "Indisponibles").test(pelle));
    }

    @Test void depenseParCategorieEtDatesInclusives() {
        assertTrue(FiltresStock.depenses("transport", 4,
                LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 5)).test(facture));
        assertFalse(FiltresStock.depenses("transport", 9, null, null).test(facture));
        assertFalse(FiltresStock.depenses("transport", 4,
                LocalDate.of(2026, 12, 6), null).test(facture));
    }

    @Test void datesInverseesNeRetournentPasDeDepense() {
        assertFalse(FiltresStock.depenses("", null,
                LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 1)).test(facture));
    }
}
