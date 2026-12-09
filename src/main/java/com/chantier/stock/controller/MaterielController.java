package com.chantier.stock.controller;
import com.chantier.stock.dao.JdbcMaterielDAO;
import com.chantier.stock.model.Materiel;
import com.chantier.util.DatabaseException;
import java.time.LocalDate;
import java.util.List;
public class MaterielController {
    private final JdbcMaterielDAO dao=new JdbcMaterielDAO();
    public List<Materiel> lister() throws DatabaseException{return dao.lister();}
    public void ajouter(String nom,String reference,String etat) throws DatabaseException{dao.ajouter(nom,reference,etat);}
    public void modifier(int id,String nom,String reference,String etat) throws DatabaseException{dao.modifier(id,nom,reference,etat);}
    public void supprimer(int id) throws DatabaseException{dao.supprimer(id);}
    public void affecter(int idMateriel,int idChantier) throws DatabaseException{dao.affecter(idMateriel,idChantier,LocalDate.now());}
    public void liberer(int idMateriel) throws DatabaseException{dao.liberer(idMateriel,LocalDate.now());}
}
