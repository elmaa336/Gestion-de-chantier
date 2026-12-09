package com.chantier.stock.dao;
import com.chantier.stock.model.*;
import com.chantier.stock.util.ConnexionMySQL;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;
import java.sql.*;
import java.util.*;
public class JdbcMouvementStockDAO {
    public void enregistrer(Connection c,MouvementStock m) throws DatabaseException {
        SqlExceptionHandler.run(() -> {
        String sql="INSERT INTO mouvement_stock(id_materiau,id_chantier,id_fournisseur,id_user,type_mouvement,quantite,date_mouvement) VALUES (?,?,?,?,?,?,?)";
        try(var ps=c.prepareStatement(sql)){
            ps.setInt(1,m.idMateriau());
            if(m.idChantier()==null)ps.setNull(2,Types.INTEGER);else ps.setInt(2,m.idChantier());
            if(m.idFournisseur()==null)ps.setNull(3,Types.INTEGER);else ps.setInt(3,m.idFournisseur());
            ps.setInt(4,m.idUser());ps.setString(5,m.type().name());ps.setBigDecimal(6,m.quantite());ps.setDate(7,java.sql.Date.valueOf(m.date()));
            ps.executeUpdate();
        }
        });
    }
    public List<MouvementStock> listerParMateriau(int id) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        var result=new ArrayList<MouvementStock>();
        String sql="SELECT * FROM mouvement_stock WHERE id_materiau=? ORDER BY date_mouvement DESC,id_mouvement DESC";
        try(var c=ConnexionMySQL.ouvrir();var ps=c.prepareStatement(sql)){
            ps.setInt(1,id);
            try(var rs=ps.executeQuery()){
                while(rs.next()){
                    result.add(new MouvementStock(rs.getInt("id_mouvement"),rs.getInt("id_materiau"),
                        (Integer)rs.getObject("id_chantier"),(Integer)rs.getObject("id_fournisseur"),rs.getInt("id_user"),
                        TypeMouvement.valueOf(rs.getString("type_mouvement").toUpperCase()),
                        rs.getBigDecimal("quantite"),rs.getDate("date_mouvement").toLocalDate()));
                }
            }
        }
        return result;
        });
    }
}
