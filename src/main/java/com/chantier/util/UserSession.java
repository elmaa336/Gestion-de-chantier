package com.chantier.util;

import com.chantier.model.Utilisateur;

import java.util.Objects;

public final class UserSession {
    private static final UserSession INSTANCE = new UserSession();

    private Utilisateur utilisateur;
    private String roleName;

    private UserSession() {
    }

    public static UserSession getInstance() {
        return INSTANCE;
    }

    public synchronized Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public synchronized String getRoleName() {
        return roleName;
    }

    public synchronized void setUtilisateur(Utilisateur utilisateur, String roleName) {
        Objects.requireNonNull(utilisateur, "L'utilisateur authentifié est obligatoire.");
        if (roleName == null || roleName.isBlank()) {
            throw new IllegalArgumentException("Le rôle de l'utilisateur authentifié est obligatoire.");
        }
        this.utilisateur = utilisateur;
        this.roleName = roleName.trim();
    }

    public synchronized void setUtilisateur(Utilisateur utilisateur) {
        this.utilisateur = Objects.requireNonNull(
                utilisateur, "L'utilisateur authentifié est obligatoire.");
        this.roleName = null;
    }

    public synchronized boolean isAdmin() {
        return hasRole("ADMIN");
    }

    public synchronized boolean hasRole(String role) {
        return utilisateur != null
                && role != null
                && roleName != null
                && roleName.equalsIgnoreCase(role.trim());
    }

    public synchronized void requireAdmin() {
        if (!isAdmin()) {
            throw new SecurityException("Accès refusé : cette opération est réservée aux administrateurs.");
        }
    }

    public synchronized void clear() {
        utilisateur = null;
        roleName = null;
    }
}
