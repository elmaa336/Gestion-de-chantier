package com.chantier.stock.dao;
import com.chantier.stock.model.*;
import com.chantier.stock.util.ConnexionMySQL;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;
import java.sql.*;
import java.util.*;
public class JdbcDepenseDAO {
    public List<Choix> chantiers() throws DatabaseException {
        return SqlExceptionHandler.call(() -> choix("SELECT id_chantier,nom FROM chantier ORDER BY nom"));
    }
    public List<Choix> categories() throws DatabaseException {
        return SqlExceptionHandler.call(() -> choix("SELECT id_categorie,libelle FROM categorie_depense ORDER BY libelle"));
    }
    private List<Choix> choix(String sql) throws SQLException {
        var result=new ArrayList<Choix>();
        try(var c=ConnexionMySQL.ouvrir();var ps=c.prepareStatement(sql);var rs=ps.executeQuery()){
            while(rs.next())result.add(new Choix(rs.getInt(1),rs.getString(2)));
        }
        return result;
    }
    public List<Depense> listerParChantier(int idChantier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        var result=new ArrayList<Depense>();
        try(var c=ConnexionMySQL.ouvrir();var ps=c.prepareStatement(
                "SELECT * FROM depense WHERE id_chantier=? ORDER BY date_depense DESC,id_depense DESC")){
            ps.setInt(1,idChantier);
            try(var rs=ps.executeQuery()){
                while(rs.next()) result.add(new Depense(rs.getInt("id_depense"),rs.getInt("id_chantier"),
                    rs.getInt("id_categorie"),(Integer)rs.getObject("id_fournisseur"),rs.getInt("id_user"),
                    rs.getString("libelle"),rs.getBigDecimal("montant"),rs.getDate("date_depense").toLocalDate(),
                    rs.getString("ref_facture")));
            }
        }
        return result;
        });
    }
    public void ajouter(Depense d) throws DatabaseException {
        SqlExceptionHandler.run(() -> {
        try(var c=ConnexionMySQL.ouvrir();var ps=c.prepareStatement(
                "INSERT INTO depense(id_chantier,id_categorie,id_fournisseur,id_user,libelle,montant,date_depense,ref_facture) VALUES(?,?,?,?,?,?,?,?)")){
            remplir(ps,d,false);ps.executeUpdate();
        }
        });
    }
    public void modifier(Depense d) throws DatabaseException {
        SqlExceptionHandler.run(() -> {
        try(var c=ConnexionMySQL.ouvrir();var ps=c.prepareStatement(
                "UPDATE depense SET id_chantier=?,id_categorie=?,id_fournisseur=?,id_user=?,libelle=?,montant=?,date_depense=?,ref_facture=? WHERE id_depense=?")){
            remplir(ps,d,true);
            if(ps.executeUpdate()!=1)throw new DatabaseException("Dépense introuvable.");
        }
        });
    }
    private void remplir(PreparedStatement ps,Depense d,boolean id) throws SQLException {
        ps.setInt(1,d.idChantier());ps.setInt(2,d.idCategorie());
        if(d.idFournisseur()==null)ps.setNull(3,Types.INTEGER);else ps.setInt(3,d.idFournisseur());
        ps.setInt(4,d.idUser());ps.setString(5,d.libelle());ps.setBigDecimal(6,d.montant());
        ps.setDate(7,java.sql.Date.valueOf(d.date()));ps.setString(8,d.refFacture());
        if(id)ps.setInt(9,d.id());
    }
    public void supprimer(int id) throws DatabaseException {
        SqlExceptionHandler.run(() -> {
        try(var c=ConnexionMySQL.ouvrir();var ps=c.prepareStatement("DELETE FROM depense WHERE id_depense=?")){
            ps.setInt(1,id);ps.executeUpdate();
        }
        });
    }
    public Budget budget(int idChantier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        String sql="SELECT c.budget_previsionnel,COALESCE(SUM(d.montant),0) depenses " +
                   "FROM chantier c LEFT JOIN depense d ON c.id_chantier=d.id_chantier " +
                   "WHERE c.id_chantier=? GROUP BY c.id_chantier,c.budget_previsionnel";
        try(var c=ConnexionMySQL.ouvrir();var ps=c.prepareStatement(sql)){
            ps.setInt(1,idChantier);
            try(var rs=ps.executeQuery()){
                if(!rs.next())throw new DatabaseException("Chantier introuvable.");
                return new Budget(rs.getBigDecimal("budget_previsionnel"),rs.getBigDecimal("depenses"));
            }
        }
        });
    }
}
