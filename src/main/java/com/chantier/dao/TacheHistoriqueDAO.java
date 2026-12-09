package com.chantier.dao;
import com.chantier.model.TacheHistorique;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;
import java.sql.*;
import java.util.*;
public class TacheHistoriqueDAO {
    public List<TacheHistorique> listerParTache(int idTache)throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        String q="SELECT h.*,u.nom AS nom_utilisateur FROM historique_tache h LEFT JOIN utilisateur u ON u.id_user=h.id_utilisateur WHERE h.id_tache=? ORDER BY h.date_modification DESC";
        List<TacheHistorique> l=new ArrayList<>();
        try(Connection c=DatabaseConnection.getInstance().getConnection();PreparedStatement s=c.prepareStatement(q)){s.setInt(1,idTache);try(ResultSet r=s.executeQuery()){while(r.next()){int id=r.getInt("id_utilisateur");Integer user=r.wasNull()?null:id;Timestamp ts=r.getTimestamp("date_modification");l.add(new TacheHistorique(r.getInt("id_historique"),idTache,user,r.getString("nom_utilisateur"),r.getInt("avancement_avant"),r.getInt("avancement_apres"),r.getString("commentaire"),ts==null?null:ts.toLocalDateTime()));}}}
        return l;
        });
    }
}
