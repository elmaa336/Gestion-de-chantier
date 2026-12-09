package com.chantier.service;

import com.chantier.model.Chantier;
import com.chantier.model.Ouvrier;
import com.chantier.model.Utilisateur;
import com.chantier.stock.service.MaterielService;
import com.chantier.util.UserSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServiceValidationTest {
    @AfterEach
    void clearUserSession() {
        UserSession.getInstance().clear();
    }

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

    @Test
    void userSessionRecognizesRolesWithoutCaseSensitivity() {
        UserSession session = UserSession.getInstance();
        session.setUtilisateur(new Utilisateur(1, "Admin", "admin", "secret", 1, true), "admin");

        assertTrue(session.isAdmin());
        assertTrue(session.hasRole("ADMIN"));

        session.clear();
        assertFalse(session.isAdmin());
    }

    @Test
    void nonAdminCannotManageUsersOrDeleteSensitiveRecords() {
        UserSession.getInstance().setUtilisateur(
                new Utilisateur(2, "Chef", "chef", "secret", 2, true), "CHEF_CHANTIER");

        SecurityException userManagement = assertThrows(
                SecurityException.class,
                () -> new UtilisateurService().listerTous());
        assertEquals("Accès refusé : cette opération est réservée aux administrateurs.",
                userManagement.getMessage());
        assertThrows(SecurityException.class, () -> new UtilisateurService().supprimer(1));
        assertThrows(SecurityException.class, () -> new ChantierService().supprimer(1));
        assertThrows(SecurityException.class, () -> new OuvrierService().supprimer(1));
        assertThrows(SecurityException.class, () -> new DepenseService().supprimer(1));
        assertThrows(SecurityException.class, () -> new PhaseService().supprimer(1));
        assertThrows(SecurityException.class, () -> new TacheService().supprimer(1));
        assertThrows(SecurityException.class,
                () -> new MateriauService().supprimer(1));
        assertThrows(SecurityException.class, () -> new MaterielService().supprimer(1));
        assertThrows(SecurityException.class,
                () -> new com.chantier.stock.service.DepenseService().supprimer(1));
    }

    @Test
    void adminCannotDisableOrDemoteTheirOwnAccount() {
        UserSession.getInstance().setUtilisateur(
                new Utilisateur(1, "Admin", "admin", "secret", 1, true), "ADMIN");
        Utilisateur demoted = new Utilisateur(1, "Admin", "admin", "secret", 2, true);

        SecurityException exception = assertThrows(
                SecurityException.class,
                () -> new UtilisateurService().modifier(demoted));

        assertEquals("Vous ne pouvez pas désactiver ou changer le rôle de votre propre compte.",
                exception.getMessage());
    }
}
