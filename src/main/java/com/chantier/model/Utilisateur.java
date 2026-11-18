package com.chantier.model;

/** Represents a row in the utilisateur table. */
public class Utilisateur {
    private int idUser;
    private String nom;
    private String login;
    private String motDePasseHash;
    private int idRole;
    private boolean actif;

    public Utilisateur() {
    }

    public Utilisateur(int idUser, String nom, String login, String motDePasseHash, int idRole, boolean actif) {
        this.idUser = idUser;
        this.nom = nom;
        this.login = login;
        this.motDePasseHash = motDePasseHash;
        this.idRole = idRole;
        this.actif = actif;
    }

    public Utilisateur(String nom, String login, String motDePasseHash, int idRole, boolean actif) {
        this(0, nom, login, motDePasseHash, idRole, actif);
    }

    public int getIdUser() {
        return idUser;
    }

    public void setIdUser(int idUser) {
        this.idUser = idUser;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getMotDePasseHash() {
        return motDePasseHash;
    }

    public void setMotDePasseHash(String motDePasseHash) {
        this.motDePasseHash = motDePasseHash;
    }

    public int getIdRole() {
        return idRole;
    }

    public void setIdRole(int idRole) {
        this.idRole = idRole;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    @Override
    public String toString() {
        return "Utilisateur{" +
                "idUser=" + idUser +
                ", nom='" + nom + '\'' +
                ", login='" + login + '\'' +
                ", idRole=" + idRole +
                ", actif=" + actif +
                '}';
    }
}
