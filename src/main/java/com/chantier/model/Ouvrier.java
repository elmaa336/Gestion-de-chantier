package com.chantier.model;

public class Ouvrier {

    private int idOuvrier;
    private String nom;
    private String prenom;
    private String cin;
    private String telephone;
    private double salaireJour;
    private int idQualification;
    private boolean actif;

    public Ouvrier() {
    }

    public Ouvrier(int idOuvrier, String nom, String prenom,
                   String cin, String telephone,
                   double salaireJour, int idQualification,
                   boolean actif) {
        this.idOuvrier = idOuvrier;
        this.nom = nom;
        this.prenom = prenom;
        this.cin = cin;
        this.telephone = telephone;
        this.salaireJour = salaireJour;
        this.idQualification = idQualification;
        this.actif = actif;
    }

    public int getIdOuvrier() {
        return idOuvrier;
    }

    public void setIdOuvrier(int idOuvrier) {
        this.idOuvrier = idOuvrier;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getCin() {
        return cin;
    }

    public void setCin(String cin) {
        this.cin = cin;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public double getSalaireJour() {
        return salaireJour;
    }

    public void setSalaireJour(double salaireJour) {
        this.salaireJour = salaireJour;
    }

    public int getIdQualification() {
        return idQualification;
    }

    public void setIdQualification(int idQualification) {
        this.idQualification = idQualification;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }
    @Override
public String toString() {
    return getNom() + " " + getPrenom();
}
}
