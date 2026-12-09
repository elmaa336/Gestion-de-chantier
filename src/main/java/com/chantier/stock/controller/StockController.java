package com.chantier.stock.controller;
import com.chantier.stock.model.*;
import com.chantier.stock.dao.*;
import com.chantier.stock.service.*;
import com.chantier.util.DatabaseException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
public class StockController {
    private final JdbcMateriauDAO materiaux=new JdbcMateriauDAO();
    private final JdbcMouvementStockDAO mouvements=new JdbcMouvementStockDAO();
    private final StockService service=new StockService(materiaux,mouvements);
    public List<Materiau> lister() throws DatabaseException{return materiaux.lister();}
    public List<Choix> chantiers() throws DatabaseException{return new JdbcDepenseDAO().chantiers();}
    public int ajouter(String nom,String unite,String seuil,String prix) throws DatabaseException{
        return materiaux.ajouter(nom,unite,new BigDecimal(seuil),new BigDecimal(prix));
    }
    public void modifier(int id,String nom,String unite,String seuil,String prix) throws DatabaseException{
        materiaux.modifier(id,nom,unite,new BigDecimal(seuil),new BigDecimal(prix));
    }
    public void supprimer(int id) throws DatabaseException{materiaux.supprimer(id);}
    public Materiau mouvement(int idMateriau,String type,String quantite,String idChantier,String idFournisseur,String idUser)
            throws DatabaseException {
        return service.enregistrer(idMateriau,entierOptionnel(idChantier),entierOptionnel(idFournisseur),
            Integer.parseInt(idUser.trim()),TypeMouvement.valueOf(type),new BigDecimal(quantite),LocalDate.now());
    }
    private Integer entierOptionnel(String valeur){return valeur==null||valeur.isBlank()?null:Integer.parseInt(valeur.trim());}
    public List<MouvementStock> historique(int idMateriau) throws DatabaseException {return mouvements.listerParMateriau(idMateriau);}
}
