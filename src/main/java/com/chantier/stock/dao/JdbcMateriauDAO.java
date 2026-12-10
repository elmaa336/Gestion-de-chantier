package com.chantier.stock.dao;
import com.chantier.stock.model.Materiau;
import com.chantier.stock.util.ConnexionMySQL;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;
import java.sql.*;
import java.util.*;
import java.math.BigDecimal;
public class JdbcMateriauDAO {
    private Materiau convertir(ResultSet r) throws SQLException {
        return new Materiau(r.getInt("id_materiau"), r.getString("nom"), r.getString("unite"),
            r.getBigDecimal("quantite_stock"), r.getBigDecimal("seuil_minimum"),
            r.getBigDecimal("prix_unitaire"));
    }
    public List<Materiau> lister() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        var result=new ArrayList<Materiau>();
        try (var c=ConnexionMySQL.ouvrir(); var ps=c.prepareStatement(
                "SELECT id_materiau,nom,unite,quantite_stock,seuil_minimum,prix_unitaire FROM materiau ORDER BY nom");
             var rs=ps.executeQuery()) {
            while(rs.next()) result.add(convertir(rs));
        }
        return result;
        });
    }
    public Optional<Materiau> trouver(int id) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        try (var c=ConnexionMySQL.ouvrir(); var ps=c.prepareStatement(
                "SELECT id_materiau,nom,unite,quantite_stock,seuil_minimum,prix_unitaire FROM materiau WHERE id_materiau=?")) {
            ps.setInt(1,id);
            try(var rs=ps.executeQuery()){return rs.next()?Optional.of(convertir(rs)):Optional.empty();}
        }
        });
    }
    public Materiau trouverPourMaj(Connection c,int id) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        try (var ps=c.prepareStatement("SELECT id_materiau,nom,unite,quantite_stock,seuil_minimum,prix_unitaire FROM materiau WHERE id_materiau=? FOR UPDATE")){
            ps.setInt(1,id);
            try(var rs=ps.executeQuery()){
                if(!rs.next()) throw new DatabaseException("Matériau introuvable (id="+id+").");
                return convertir(rs);
            }
        }
        });
    }
    public int ajouter(String nom,String unite,BigDecimal seuil,BigDecimal prix) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        new Materiau(0,nom,unite,BigDecimal.ZERO,seuil,prix);
        String sql="INSERT INTO materiau (nom,unite,quantite_stock,seuil_minimum,prix_unitaire) VALUES (?,?,0,?,?)";
        try(var c=ConnexionMySQL.ouvrir();var ps=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){
            ps.setString(1,nom.trim());ps.setString(2,unite.trim());ps.setBigDecimal(3,seuil);ps.setBigDecimal(4,prix);
            ps.executeUpdate();
            try(var keys=ps.getGeneratedKeys()){
                if (!keys.next()) {
                    throw new DatabaseException("La création du matériau a échoué, aucun identifiant n'a été généré.");
                }
                return keys.getInt(1);
            }
        }
        });
    }
    /** Ne modifie pas quantite_stock : les changements de quantité passent par MouvementStock. */
    public boolean modifier(int id,String nom,String unite,BigDecimal seuil,BigDecimal prix) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        new Materiau(id,nom,unite,BigDecimal.ZERO,seuil,prix);
        try(var c=ConnexionMySQL.ouvrir();var ps=c.prepareStatement(
                "UPDATE materiau SET nom=?,unite=?,seuil_minimum=?,prix_unitaire=? WHERE id_materiau=?")){
            ps.setString(1,nom.trim());ps.setString(2,unite.trim());ps.setBigDecimal(3,seuil);ps.setBigDecimal(4,prix);ps.setInt(5,id);
            return ps.executeUpdate()==1;
        }
        });
    }
    public boolean supprimer(int id) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        try(var c=ConnexionMySQL.ouvrir();var ps=c.prepareStatement("DELETE FROM materiau WHERE id_materiau=?")){
            ps.setInt(1,id); return ps.executeUpdate()==1;
        }
        });
    }
    public void mettreAJourStock(Connection c,int id,BigDecimal nouveau) throws DatabaseException {
        SqlExceptionHandler.run(() -> {
        try(var ps=c.prepareStatement("UPDATE materiau SET quantite_stock=? WHERE id_materiau=?")){
            ps.setBigDecimal(1,nouveau);ps.setInt(2,id);
            if(ps.executeUpdate()!=1)throw new DatabaseException("Mise à jour du stock impossible.");
        }
        });
    }
}
