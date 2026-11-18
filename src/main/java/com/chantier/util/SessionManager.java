package com.chantier.util;

import com.chantier.model.Utilisateur;

/** Holds the utilisateur authenticated in the current application session. */
public final class SessionManager {
    private static Utilisateur utilisateur;

    private SessionManager() {
    }

    public static synchronized Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public static synchronized void setUtilisateur(Utilisateur authenticatedUtilisateur) {
        if (authenticatedUtilisateur == null) {
            throw new IllegalArgumentException("Authenticated utilisateur cannot be null.");
        }
        utilisateur = authenticatedUtilisateur;
    }

    public static synchronized void clear() {
        utilisateur = null;
    }
}
