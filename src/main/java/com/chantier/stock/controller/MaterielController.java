package com.chantier.stock.controller;
import com.chantier.stock.dao.JdbcMaterielDAO;
import com.chantier.stock.model.Materiel;
import java.time.LocalDate;
import java.sql.SQLException;
import java.util.List;
public class MaterielController {
    private final JdbcMaterielDAO dao=new JdbcMaterielDAO();
    public List<Materiel> lister() throws SQLException{return dao.lister();}
    public void ajouter(String nom,String reference,String etat) throws SQLException{dao.ajouter(nom,reference,etat);}
    public void modifier(int id,String nom,String reference,String etat) throws SQLException{dao.modifier(id,nom,reference,etat);}
    public void supprimer(int id) throws SQLException{dao.supprimer(id);}
    public void affecter(int idMateriel,int idChantier) throws SQLException{dao.affecter(idMateriel,idChantier,LocalDate.now());}
    public void liberer(int idMateriel) throws SQLException{dao.liberer(idMateriel,LocalDate.now());}
}
