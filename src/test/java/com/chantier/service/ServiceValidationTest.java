package com.chantier.service;

import com.chantier.model.Chantier;
import com.chantier.model.Ouvrier;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ServiceValidationTest {
    @Test
    void chantierServiceRejectsMissingNameBeforeDatabaseAccess() {
        Chantier chantier = new Chantier(
                "", null, null, BigDecimal.ZERO, "En cours", null, null, null, null);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new ChantierService().ajouter(chantier));

        assertEquals("Le nom du chantier est obligatoire.", exception.getMessage());
    }

    @Test
    void ouvrierServiceRejectsNonFiniteSalaryBeforeDatabaseAccess() {
        Ouvrier ouvrier = new Ouvrier(0, "Nom", "Prénom", "AB123", "0600000000",
                Double.POSITIVE_INFINITY, 1, true);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new OuvrierService().ajouter(ouvrier));

        assertEquals("Le salaire journalier doit être un nombre positif ou nul.", exception.getMessage());
    }

    @Test
    void stockExpenseServiceRejectsInvalidAmount() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new com.chantier.stock.service.DepenseService()
                        .creer(0, 1, 1, 1, "Transport", "pas-un-montant", null));

        assertEquals("Le montant doit être un nombre valide.", exception.getMessage());
    }
}
