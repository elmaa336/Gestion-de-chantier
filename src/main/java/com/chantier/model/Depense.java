
package com.chantier.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Depense {

    private int idDepense;
    private int idChantier;
    private int idCategorie;
    private Integer idFournisseur;
    private int idUser;
    private String libelle;
    private BigDecimal montant;
    private LocalDate dateDepense;
    private String refFacture;

    public Depense() {
    }

    public Depense(int idChantier, int idCategorie,
                   Integer idFournisseur, int idUser,
                   String libelle, BigDecimal montant,
                   LocalDate dateDepense, String refFacture) {

        this.idChantier = idChantier;
        this.idCategorie = idCategorie;
        this.idFournisseur = idFournisseur;
        this.idUser = idUser;
        this.libelle = libelle;
        this.montant = montant;
        this.dateDepense = dateDepense;
        this.refFacture = refFacture;
    }

    public int getIdDepense() {
        return idDepense;
    }

    public void setIdDepense(int idDepense) {
        this.idDepense = idDepense;
    }

    public int getIdChantier() {
        return idChantier;
    }

    public void setIdChantier(int idChantier) {
        this.idChantier = idChantier;
    }

    public int getIdCategorie() {
        return idCategorie;
    }

    public void setIdCategorie(int idCategorie) {
        this.idCategorie = idCategorie;
    }

    public Integer getIdFournisseur() {
        return idFournisseur;
    }

    public void setIdFournisseur(Integer idFournisseur) {
        this.idFournisseur = idFournisseur;
    }

    public int getIdUser() {
        return idUser;
    }

    public void setIdUser(int idUser) {
        this.idUser = idUser;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public LocalDate getDateDepense() {
        return dateDepense;
    }

    public void setDateDepense(LocalDate dateDepense) {
        this.dateDepense = dateDepense;
    }

    public String getRefFacture() {
        return refFacture;
    }

    public void setRefFacture(String refFacture) {
        this.refFacture = refFacture;
    }
}
