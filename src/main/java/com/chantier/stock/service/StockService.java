package com.chantier.stock.service;
import com.chantier.stock.dao.*;
import com.chantier.stock.model.*;
import com.chantier.stock.util.ConnexionMySQL;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;
import java.sql.SQLException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
/** Un mouvement et sa mise à jour de stock sont enregistrés dans la MÊME transaction SQL. */
public class StockService {
    private final JdbcMateriauDAO materiaux;
    private final JdbcMouvementStockDAO mouvements;
    public StockService(){
        this(new JdbcMateriauDAO(),new JdbcMouvementStockDAO());
    }
    public StockService(JdbcMateriauDAO materiaux,JdbcMouvementStockDAO mouvements){
        this.materiaux=materiaux;this.mouvements=mouvements;
    }
    public List<MouvementStock> historique(int idMateriau) throws DatabaseException {
        if (idMateriau <= 0) {
            throw new IllegalArgumentException("L'identifiant du matériau doit être positif.");
        }
        return mouvements.listerParMateriau(idMateriau);
    }
    public Materiau enregistrer(int idMateriau,Integer idChantier,Integer idFournisseur,int idUser,
                               TypeMouvement type,BigDecimal quantite,LocalDate date) throws DatabaseException {
        if (idMateriau <= 0) throw new IllegalArgumentException("L'identifiant du matériau doit être positif.");
        if (idChantier != null && idChantier <= 0) throw new IllegalArgumentException("L'identifiant du chantier doit être positif.");
        if (idFournisseur != null && idFournisseur <= 0) throw new IllegalArgumentException("L'identifiant du fournisseur doit être positif.");
        if (idUser <= 0) throw new IllegalArgumentException("L'identifiant de l'utilisateur doit être positif.");
        if (type == null) throw new IllegalArgumentException("Le type de mouvement est obligatoire.");
        if (date == null) throw new IllegalArgumentException("La date du mouvement est obligatoire.");
        if(quantite==null||quantite.signum()<=0) throw new IllegalArgumentException("Quantité positive requise.");
        if(type==TypeMouvement.SORTIE && idChantier==null)
            throw new IllegalArgumentException("Un chantier est requis pour une sortie.");
        MouvementStock mouvement=new MouvementStock(0,idMateriau,idChantier,idFournisseur,idUser,type,quantite,date);
        return SqlExceptionHandler.call(() -> {
            try(var connection=ConnexionMySQL.ouvrir()){
                connection.setAutoCommit(false);
                try {
                    Materiau precedent=materiaux.trouverPourMaj(connection,idMateriau);
                    BigDecimal nouveauStock=ReglesStock.stockApres(precedent.quantiteStock(),quantite,type);
                    mouvements.enregistrer(connection,mouvement);
                    materiaux.mettreAJourStock(connection,idMateriau,nouveauStock);
                    connection.commit();
                    com.chantier.util.BusEvenementsDonnees.getInstance()
                            .notifier(com.chantier.util.BusEvenementsDonnees.TypeEvenement.STOCK);
                    return new Materiau(precedent.id(),precedent.nom(),precedent.unite(),nouveauStock,
                                        precedent.seuilMinimum(),precedent.prixUnitaire());
                }catch(SQLException|DatabaseException|RuntimeException exception){
                    try {
                        connection.rollback();
                    } catch (SQLException rollbackFailure) {
                        exception.addSuppressed(rollbackFailure);
                    }
                    throw exception;
                }
            }
        });
    }
}
