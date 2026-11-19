package com.chantier.model;

public class Qualification {

    private int idQualification;
    private String libelle;

    public Qualification() {
    }

    public Qualification(int idQualification, String libelle) {
        this.idQualification = idQualification;
        this.libelle = libelle;
    }

    public int getIdQualification() {
        return idQualification;
    }

    public void setIdQualification(int idQualification) {
        this.idQualification = idQualification;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
