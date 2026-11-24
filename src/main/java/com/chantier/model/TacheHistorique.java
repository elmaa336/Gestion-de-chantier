package com.chantier.model;
import java.time.LocalDateTime;
public class TacheHistorique {
    private final int idHistorique,idTache,avancementAvant,avancementApres;
    private final Integer idUtilisateur;
    private final String nomUtilisateur,commentaire;
    private final LocalDateTime dateModification;
    public TacheHistorique(int idHistorique,int idTache,Integer idUtilisateur,String nomUtilisateur,int avancementAvant,int avancementApres,String commentaire,LocalDateTime dateModification){this.idHistorique=idHistorique;this.idTache=idTache;this.idUtilisateur=idUtilisateur;this.nomUtilisateur=nomUtilisateur;this.avancementAvant=avancementAvant;this.avancementApres=avancementApres;this.commentaire=commentaire;this.dateModification=dateModification;}
    public int getIdHistorique(){return idHistorique;} public int getIdTache(){return idTache;} public Integer getIdUtilisateur(){return idUtilisateur;}
    public String getNomUtilisateur(){return nomUtilisateur;} public int getAvancementAvant(){return avancementAvant;} public int getAvancementApres(){return avancementApres;}
    public String getCommentaire(){return commentaire;} public LocalDateTime getDateModification(){return dateModification;}
}
