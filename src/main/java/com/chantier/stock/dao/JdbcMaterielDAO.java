package com.chantier.stock.dao;
import com.chantier.stock.model.Materiel;
import com.chantier.stock.util.ConnexionMySQL;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
public class JdbcMaterielDAO {
    public List<Materiel> lister() throws SQLException {
        var list=new ArrayList<Materiel>();
        try(var c=ConnexionMySQL.ouvrir();var ps=c.prepareStatement("SELECT * FROM materiel ORDER BY nom");var rs=ps.executeQuery()){
            while(rs.next())list.add(new Materiel(rs.getInt("id_materiel"),rs.getString("nom"),
                rs.getString("reference"),rs.getString("etat"),rs.getBoolean("disponible")));
        }
        return list;
    }
    public void ajouter(String nom,String reference,String etat) throws SQLException {
        new Materiel(0,nom,reference,etat,true);
        try(var c=ConnexionMySQL.ouvrir();var ps=c.prepareStatement(
                "INSERT INTO materiel(nom,reference,etat,disponible) VALUES (?,?,?,TRUE)")){
            ps.setString(1,nom);ps.setString(2,reference);ps.setString(3,etat);ps.executeUpdate();
        }
    }
    public void modifier(int id,String nom,String reference,String etat) throws SQLException {
        new Materiel(id,nom,reference,etat,true);
        try(var c=ConnexionMySQL.ouvrir();var ps=c.prepareStatement(
                "UPDATE materiel SET nom=?,reference=?,etat=? WHERE id_materiel=?")){
            ps.setString(1,nom);ps.setString(2,reference);ps.setString(3,etat);ps.setInt(4,id);
            if(ps.executeUpdate()!=1)throw new SQLException("Matériel introuvable.");
        }
    }
    public void supprimer(int id) throws SQLException {
        try(var c=ConnexionMySQL.ouvrir();var ps=c.prepareStatement("DELETE FROM materiel WHERE id_materiel=?")){
            ps.setInt(1,id);ps.executeUpdate();
        }
    }
    public void affecter(int idMateriel,int idChantier,LocalDate debut) throws SQLException {
        try(var c=ConnexionMySQL.ouvrir()){
            c.setAutoCommit(false);
            try{
                boolean disponible;
                try(var ps=c.prepareStatement("SELECT disponible FROM materiel WHERE id_materiel=? FOR UPDATE")){
                    ps.setInt(1,idMateriel);
                    try(var rs=ps.executeQuery()){
                        if(!rs.next())throw new SQLException("Matériel introuvable.");
                        disponible=rs.getBoolean(1);
                    }
                }
                if(!disponible)throw new IllegalArgumentException("Matériel déjà affecté.");
                try(var ps=c.prepareStatement("INSERT INTO affectation_materiel(id_materiel,id_chantier,date_debut,date_fin) VALUES (?,?,?,NULL)")){
                    ps.setInt(1,idMateriel);ps.setInt(2,idChantier);ps.setDate(3,java.sql.Date.valueOf(debut));ps.executeUpdate();
                }
                try(var ps=c.prepareStatement("UPDATE materiel SET disponible=FALSE WHERE id_materiel=?")){
                    ps.setInt(1,idMateriel);ps.executeUpdate();
                }
                c.commit();
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
    public void liberer(int idMateriel,LocalDate dateFin) throws SQLException {
        try(var c=ConnexionMySQL.ouvrir()){
            c.setAutoCommit(false);
            try{
                int changed;
                try(var ps=c.prepareStatement("UPDATE affectation_materiel SET date_fin=? WHERE id_materiel=? AND date_fin IS NULL AND date_debut<=?")){
                    ps.setDate(1,java.sql.Date.valueOf(dateFin));ps.setInt(2,idMateriel);ps.setDate(3,java.sql.Date.valueOf(dateFin));
                    changed=ps.executeUpdate();
                }
                if(changed!=1)throw new IllegalArgumentException("Affectation en cours introuvable ou date invalide.");
                try(var ps=c.prepareStatement("UPDATE materiel SET disponible=TRUE WHERE id_materiel=?")){
                    ps.setInt(1,idMateriel);ps.executeUpdate();
                }
                c.commit();
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
}
