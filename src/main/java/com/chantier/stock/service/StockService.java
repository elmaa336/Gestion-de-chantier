package com.chantier.stock.service;
import com.chantier.stock.dao.*;
import com.chantier.stock.model.*;
import com.chantier.stock.util.ConnexionMySQL;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;
import java.sql.SQLException;
import java.math.BigDecimal;
import java.time.LocalDate;
/** Un mouvement et sa mise à jour de stock sont enregistrés dans la MÊME transaction SQL. */
public class StockService {
    private final JdbcMateriauDAO materiaux;
    private final JdbcMouvementStockDAO mouvements;
    public StockService(JdbcMateriauDAO materiaux,JdbcMouvementStockDAO mouvements){
        this.materiaux=materiaux;this.mouvements=mouvements;
    }
    public Materiau enregistrer(int idMateriau,Integer idChantier,Integer idFournisseur,int idUser,
                               TypeMouvement type,BigDecimal quantite,LocalDate date) throws DatabaseException {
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
