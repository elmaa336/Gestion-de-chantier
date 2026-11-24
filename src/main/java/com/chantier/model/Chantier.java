package com.chantier.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Chantier {

    private int idChantier;
    private String nom;
    private String client;
    private String adresse;
    private BigDecimal budgetPrevisionnel;
    private String etat;
    private LocalDate dateDebut;
    private LocalDate dateFinPrevue;
    private Integer idChef;
    private Integer idConducteur;
    private int avancement;

    public Chantier() {
        this.budgetPrevisionnel = BigDecimal.ZERO;
        this.etat = "En cours";
    }

    public Chantier(String nom, String client, String adresse, BigDecimal budgetPrevisionnel,
                    String etat, LocalDate dateDebut, LocalDate dateFinPrevue,
                    Integer idChef, Integer idConducteur) {
        this.nom = nom;
        this.client = client;
        this.adresse = adresse;
        this.budgetPrevisionnel = budgetPrevisionnel != null ? budgetPrevisionnel : BigDecimal.ZERO;
        this.etat = (etat != null && !etat.isBlank()) ? etat : "En cours";
        this.dateDebut = dateDebut;
        this.dateFinPrevue = dateFinPrevue;
        this.idChef = idChef;
        this.idConducteur = idConducteur;
    }

    public Chantier(int idChantier, String nom, String client, String adresse, BigDecimal budgetPrevisionnel,
                    String etat, LocalDate dateDebut, LocalDate dateFinPrevue,
                    Integer idChef, Integer idConducteur) {
        this(nom, client, adresse, budgetPrevisionnel, etat, dateDebut, dateFinPrevue, idChef, idConducteur);
        this.idChantier = idChantier;
    }

    public int getAvancement() { return avancement; }
    public void setAvancement(int avancement) { this.avancement = Math.max(0, Math.min(100, avancement)); }
    public int calculerAvancement() { return avancement; }

    public int getIdChantier() {
        return idChantier;
    }

    public void setIdChantier(int idChantier) {
        this.idChantier = idChantier;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getClient() {
        return client;
    }

    public void setClient(String client) {
        this.client = client;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public BigDecimal getBudgetPrevisionnel() {
        return budgetPrevisionnel;
    }

    public void setBudgetPrevisionnel(BigDecimal budgetPrevisionnel) {
        this.budgetPrevisionnel = budgetPrevisionnel;
    }

    public String getEtat() {
        return etat;
    }

    public void setEtat(String etat) {
        this.etat = etat;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDate dateDebut) {
        this.dateDebut = dateDebut;
    }

    public LocalDate getDateFinPrevue() {
        return dateFinPrevue;
    }

    public void setDateFinPrevue(LocalDate dateFinPrevue) {
        this.dateFinPrevue = dateFinPrevue;
    }

    public Integer getIdChef() {
        return idChef;
    }

    public void setIdChef(Integer idChef) {
        this.idChef = idChef;
    }

    public Integer getIdConducteur() {
        return idConducteur;
    }

    public void setIdConducteur(Integer idConducteur) {
        this.idConducteur = idConducteur;
    }

    @Override
    public String toString() {
        return nom + (client != null && !client.isBlank() ? " (" + client + ")" : "");
    }
}