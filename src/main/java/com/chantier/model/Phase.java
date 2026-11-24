package com.chantier.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Phase d'un chantier, ordonnée dans son planning. */
public class Phase {
    private int idPhase;
    private int idChantier;
    private String nom;
    private int ordre;
    private LocalDate dateDebut;
    private LocalDate dateFinPrevue;
    private String etat = "A faire";
    private final List<Tache> taches = new ArrayList<>();

    public Phase() { }
    public Phase(int idPhase, int idChantier, String nom, int ordre, LocalDate dateDebut, LocalDate dateFinPrevue, String etat) {
        this.idPhase=idPhase; this.idChantier=idChantier; this.nom=nom; this.ordre=ordre;
        this.dateDebut=dateDebut; this.dateFinPrevue=dateFinPrevue; this.etat=etat;
    }
    public int getIdPhase(){return idPhase;} public void setIdPhase(int v){idPhase=v;}
    public int getIdChantier(){return idChantier;} public void setIdChantier(int v){idChantier=v;}
    public String getNom(){return nom;} public void setNom(String v){nom=v;}
    public int getOrdre(){return ordre;} public void setOrdre(int v){ordre=v;}
    public LocalDate getDateDebut(){return dateDebut;} public void setDateDebut(LocalDate v){dateDebut=v;}
    public LocalDate getDateFinPrevue(){return dateFinPrevue;} public void setDateFinPrevue(LocalDate v){dateFinPrevue=v;}
    public String getEtat(){return etat;} public void setEtat(String v){etat=v;}
    public List<Tache> getTaches(){return taches;}
    public int calculerAvancement(){return taches.isEmpty()?0:(int)Math.round(taches.stream().mapToInt(Tache::getAvancement).average().orElse(0));}
    public boolean estEnRetard(){return dateFinPrevue!=null && LocalDate.now().isAfter(dateFinPrevue) && !"Terminée".equalsIgnoreCase(etat);}
    @Override public String toString(){return ordre+". "+nom;}
}
