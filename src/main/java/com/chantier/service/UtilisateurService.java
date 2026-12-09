package com.chantier.service;

import com.chantier.dao.UtilisateurDAO;
import com.chantier.model.Utilisateur;
import com.chantier.util.DatabaseException;
import com.chantier.util.UserSession;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public class UtilisateurService {
    private final UtilisateurDAO utilisateurDAO;

    public UtilisateurService() {
        this(new UtilisateurDAO());
    }

    public UtilisateurService(UtilisateurDAO utilisateurDAO) {
        this.utilisateurDAO = Objects.requireNonNull(utilisateurDAO, "utilisateurDAO");
    }

    public Utilisateur authentifier(String login, String motDePasse) throws DatabaseException {
        requireText(login, "L'identifiant est obligatoire.");
        requireText(motDePasse, "Le mot de passe est obligatoire.");
        return utilisateurDAO.authentifier(login.trim(), motDePasse);
    }

    public Utilisateur trouverParId(int id) throws DatabaseException {
        requireAdmin();
        requirePositive(id, "L'identifiant de l'utilisateur doit être positif.");
        return utilisateurDAO.trouverParId(id);
    }

    public List<Utilisateur> listerTous() throws DatabaseException {
        requireAdmin();
        return utilisateurDAO.listerTous();
    }

    public Map<Integer, String> listerRoles() throws DatabaseException {
        requireAdmin();
        return utilisateurDAO.listerRoles();
    }

    public String nomRole(int idRole) throws DatabaseException {
        requirePositive(idRole, "L'identifiant du rôle doit être positif.");
        return utilisateurDAO.nomRole(idRole);
    }

    public void ajouter(Utilisateur utilisateur) throws DatabaseException {
        requireAdmin();
        valider(utilisateur, false);
        utilisateurDAO.ajouter(utilisateur);
    }

    public boolean modifier(Utilisateur utilisateur) throws DatabaseException {
        requireAdmin();
        valider(utilisateur, true);
        Utilisateur connected = UserSession.getInstance().getUtilisateur();
        if (connected != null
                && connected.getIdUser() == utilisateur.getIdUser()
                && (connected.getIdRole() != utilisateur.getIdRole() || !utilisateur.isActif())) {
            throw new SecurityException("Vous ne pouvez pas désactiver ou changer le rôle de votre propre compte.");
        }
        return utilisateurDAO.modifier(utilisateur);
    }

    public boolean supprimer(int id) throws DatabaseException {
        requireAdmin();
        requirePositive(id, "L'identifiant de l'utilisateur doit être positif.");
        Utilisateur connected = UserSession.getInstance().getUtilisateur();
        if (connected != null && connected.getIdUser() == id) {
            throw new SecurityException("Vous ne pouvez pas supprimer votre propre compte pendant la session.");
        }
        return utilisateurDAO.supprimer(id);
    }

    private void requireAdmin() {
        UserSession.getInstance().requireAdmin();
    }

    private void valider(Utilisateur utilisateur, boolean modification) {
        if (utilisateur == null) {
            throw new IllegalArgumentException("Les informations de l'utilisateur sont obligatoires.");
        }
        if (modification) {
            requirePositive(utilisateur.getIdUser(), "L'identifiant de l'utilisateur doit être positif.");
        }
        requireText(utilisateur.getNom(), "Le nom de l'utilisateur est obligatoire.");
        requireText(utilisateur.getLogin(), "L'identifiant de connexion est obligatoire.");
        requirePositive(utilisateur.getIdRole(), "Le rôle de l'utilisateur est obligatoire.");
    }

    private void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

    private void requirePositive(int value, String message) {
        if (value <= 0) {
            throw new IllegalArgumentException(message);
        }
    }
}
