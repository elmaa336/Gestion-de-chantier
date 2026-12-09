package com.chantier.dao;

import com.chantier.model.Chantier;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChantierDAOTest {

    private final ChantierDAO chantierDAO = new ChantierDAO();

    @Test
    void testCrudChantier() throws SQLException {
        // 1. Ajout
        Chantier chantier = new Chantier(
                "Chantier Test Villa",
                "Client Atlas",
                "Taroudant",
                new BigDecimal("450000.00"),
                "En cours",
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2027, 5, 30),
                null,
                null
        );

        int id = chantierDAO.ajouter(chantier);
        assertTrue(id > 0);

        // 2. Affichage / Lecture par ID
        Chantier trouve = chantierDAO.trouverParId(id);
        assertNotNull(trouve);
        assertEquals("Chantier Test Villa", trouve.getNom());
        assertEquals("Client Atlas", trouve.getClient());

        List<Chantier> tous = chantierDAO.listerTous();
        assertTrue(tous.stream().anyMatch(c -> c.getIdChantier() == id));

        // 3. Modification
        trouve.setNom("Chantier Test Modifié");
        trouve.setEtat("Terminé");
        assertTrue(chantierDAO.modifier(trouve));

        Chantier apresModif = chantierDAO.trouverParId(id);
        assertNotNull(apresModif);
        assertEquals("Chantier Test Modifié", apresModif.getNom());
        assertEquals("Terminé", apresModif.getEtat());

        // 4. Suppression
        assertTrue(chantierDAO.supprimer(id));
        assertNull(chantierDAO.trouverParId(id));
    }
}