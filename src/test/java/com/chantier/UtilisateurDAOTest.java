package com.chantier;

import com.chantier.dao.UtilisateurDAO;
import com.chantier.model.Utilisateur;
import com.chantier.util.DatabaseConnection;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UtilisateurDAOTest {
    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();

    @Test
    void authenticatesSeededAdmin() throws SQLException {
        Utilisateur utilisateur = utilisateurDAO.authentifier("admin", "admin123");

        assertNotNull(utilisateur);
        assertEquals("admin", utilisateur.getLogin());
    }

    @Test
    void rejectsInvalidCredentials() throws SQLException {
        assertNull(utilisateurDAO.authentifier("admin", "wrong-password"));
    }

    @Test
    void completesCrudCycle() throws SQLException {
        int adminRoleId = findAdminRoleId();
        String login = "dao-test-" + UUID.randomUUID();
        Utilisateur utilisateur = new Utilisateur("DAO Test", login, "temporary-password", adminRoleId, true);

        try {
            utilisateurDAO.ajouter(utilisateur);
            assertTrue(utilisateur.getIdUser() > 0);

            Utilisateur found = utilisateurDAO.trouverParId(utilisateur.getIdUser());
            assertNotNull(found);
            assertEquals(login, found.getLogin());
            assertEquals("DAO Test", found.getNom());
            assertEquals(adminRoleId, found.getIdRole());
            assertTrue(found.isActif());
            assertTrue(utilisateurDAO.listerTous().stream()
                    .anyMatch(item -> item.getIdUser() == utilisateur.getIdUser()));

            found.setNom("DAO Test Updated");
            found.setLogin(login + "-updated");
            assertTrue(utilisateurDAO.modifier(found));

            Utilisateur updated = utilisateurDAO.trouverParId(utilisateur.getIdUser());
            assertNotNull(updated);
            assertEquals("DAO Test Updated", updated.getNom());
            assertEquals(login + "-updated", updated.getLogin());
        } finally {
            if (utilisateur.getIdUser() > 0) {
                assertTrue(utilisateurDAO.supprimer(utilisateur.getIdUser()));
            }
        }

        assertNull(utilisateurDAO.trouverParId(utilisateur.getIdUser()));
    }

    private int findAdminRoleId() throws SQLException {
        String sql = "SELECT id_role FROM role WHERE libelle = ?";
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "ADMIN");
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new SQLException("The ADMIN role seed is missing.");
                }
                return resultSet.getInt("id_role");
            }
        }
    }
}
