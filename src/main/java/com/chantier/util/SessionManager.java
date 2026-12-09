package com.chantier.util;

import com.chantier.model.Utilisateur;

/** Compatibility facade for modules that still use the original session API. */
public final class SessionManager {
    private SessionManager() {
    }

    public static synchronized Utilisateur getUtilisateur() {
        return UserSession.getInstance().getUtilisateur();
    }

    public static synchronized void setUtilisateur(Utilisateur authenticatedUtilisateur) {
        UserSession.getInstance().setUtilisateur(authenticatedUtilisateur);
    }

    public static synchronized void clear() {
        UserSession.getInstance().clear();
    }
}
