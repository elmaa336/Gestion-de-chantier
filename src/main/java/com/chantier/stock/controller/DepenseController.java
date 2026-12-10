package com.chantier.stock.controller;
import com.chantier.stock.dao.JdbcDepenseDAO;
import com.chantier.stock.model.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
public class DepenseController {
    private final JdbcDepenseDAO dao=new JdbcDepenseDAO();
    public List<Choix> chantiers() throws SQLException{return dao.chantiers();}
    public List<Choix> categories() throws SQLException{return dao.categories();}
    public List<Depense> lister(int idChantier) throws SQLException{return dao.listerParChantier(idChantier);}
    public Budget budget(int idChantier) throws SQLException{return dao.budget(idChantier);}
    public void ajouter(Depense depense) throws SQLException{dao.ajouter(depense);}
    public void modifier(Depense depense) throws SQLException{dao.modifier(depense);}
    public void supprimer(int id) throws SQLException{dao.supprimer(id);}
    public Depense creer(int id,int idChantier,int idCategorie,int idUser,String libelle,String montant,LocalDate date){
        return new Depense(id,idChantier,idCategorie,null,idUser,libelle,new BigDecimal(montant),date,null);
    }
}
