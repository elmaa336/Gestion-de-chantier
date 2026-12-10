
package com.chantier.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Pointage {

    private int idPointage;
    private int idOuvrier;
    private int idChantier;
    private int idUser;
    private LocalDate datePointage;
    private String statut;
    private BigDecimal heures;
    private String nomOuvrier;
    private String nomChantier;

    // Constructeur vide
    public Pointage() {
    }

    // Constructeur avec paramètres
    public Pointage(int idOuvrier, int idChantier, int idUser,
                    LocalDate datePointage, String statut,
                    BigDecimal heures) {

        this.idOuvrier = idOuvrier;
        this.idChantier = idChantier;
        this.idUser = idUser;
        this.datePointage = datePointage;
        this.statut = statut;
        this.heures = heures;
    }

    public int getIdPointage() {
        return idPointage;
    }

    public void setIdPointage(int idPointage) {
        this.idPointage = idPointage;
    }

    public int getIdOuvrier() {
        return idOuvrier;
    }

    public void setIdOuvrier(int idOuvrier) {
        this.idOuvrier = idOuvrier;
    }

    public int getIdChantier() {
        return idChantier;
    }

    public void setIdChantier(int idChantier) {
        this.idChantier = idChantier;
    }

    public int getIdUser() {
        return idUser;
    }

    public void setIdUser(int idUser) {
        this.idUser = idUser;
    }

    public LocalDate getDatePointage() {
        return datePointage;
    }

    public void setDatePointage(LocalDate datePointage) {
        this.datePointage = datePointage;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public BigDecimal getHeures() {
        return heures;
    }

    public void setHeures(BigDecimal heures) {
        this.heures = heures;
    }

    public String getNomOuvrier() { return nomOuvrier; }
    public void setNomOuvrier(String nomOuvrier) { this.nomOuvrier = nomOuvrier; }
    public String getNomChantier() { return nomChantier; }
    public void setNomChantier(String nomChantier) { this.nomChantier = nomChantier; }

    @Override
    public String toString() {
        return "Pointage{" +
                "idPointage=" + idPointage +
                ", idOuvrier=" + idOuvrier +
                ", idChantier=" + idChantier +
                ", idUser=" + idUser +
                ", datePointage=" + datePointage +
                ", statut='" + statut + '\'' +
                ", heures=" + heures +
                '}';
    }
}
