package com.chantier.model;

import java.time.LocalDate;

/** Tâche rattachée à une phase et confiée à un ouvrier. */
public class Tache {
    private int idTache;
    private int idPhase;
    private int avancement;
    private Integer idOuvrierResponsable;
    private String titre;
    private String statut = "A faire";
    private LocalDate dateDebut;
    private LocalDate dateFinPrevue;
    private LocalDate dateFinReelle;
    private String nomResponsable;

    public Tache() {
    }

    public Tache(
            int idTache,
            int idPhase,
            Integer idOuvrierResponsable,
            String titre,
            LocalDate dateDebut,
            LocalDate dateFinPrevue,
            LocalDate dateFinReelle,
            int avancement,
            String statut,
            String nomResponsable
    ) {
        this.idTache = idTache;
        this.idPhase = idPhase;
        this.idOuvrierResponsable = idOuvrierResponsable;
        this.titre = titre;
        this.dateDebut = dateDebut;
        this.dateFinPrevue = dateFinPrevue;
        this.dateFinReelle = dateFinReelle;
        this.avancement = avancement;
        this.statut = statut;
        this.nomResponsable = nomResponsable;
    }

    public int getIdTache() { return idTache; }
    public void setIdTache(int idTache) { this.idTache = idTache; }

    public int getIdPhase() { return idPhase; }
    public void setIdPhase(int idPhase) { this.idPhase = idPhase; }

    public Integer getIdOuvrierResponsable() { return idOuvrierResponsable; }
    public void setIdOuvrierResponsable(Integer idOuvrierResponsable) {
        this.idOuvrierResponsable = idOuvrierResponsable;
    }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateFinPrevue() { return dateFinPrevue; }
    public void setDateFinPrevue(LocalDate dateFinPrevue) {
        this.dateFinPrevue = dateFinPrevue;
    }

    public LocalDate getDateFinReelle() { return dateFinReelle; }
    public void setDateFinReelle(LocalDate dateFinReelle) {
        this.dateFinReelle = dateFinReelle;
    }

    public int getAvancement() { return avancement; }

    public void setAvancement(int avancement) {
        if (avancement < 0 || avancement > 100) {
            throw new IllegalArgumentException(
                    "L'avancement doit être compris entre 0 et 100."
            );
        }
        this.avancement = avancement;
    }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public String getNomResponsable() { return nomResponsable; }
    public void setNomResponsable(String nomResponsable) {
        this.nomResponsable = nomResponsable;
    }

    public boolean estEnRetard() {
        return dateFinPrevue != null
                && LocalDate.now().isAfter(dateFinPrevue)
                && avancement < 100;
    }

    public void actualiserStatut() {
        if (avancement == 100) {
            statut = "Terminée";
            if (dateFinReelle == null) {
                dateFinReelle = LocalDate.now();
            }
        } else {
            statut = avancement == 0 ? "A faire" : "En cours";
            dateFinReelle = null;
        }
    }
}