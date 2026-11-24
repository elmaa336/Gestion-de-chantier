package com.chantier.dao;

import com.chantier.model.Phase;
import com.chantier.util.DatabaseConnection;
import java.sql.*;
import java.util.*;

/** AccÃ¨s JDBC aux phases d'un chantier. */
public class PhaseDAO {
    public List<Phase> listerParChantier(int idChantier) throws SQLException {
        String sql="SELECT id_phase,id_chantier,nom,ordre,date_debut,date_fin_prevue,etat FROM phase WHERE id_chantier=? ORDER BY ordre,id_phase";
        List<Phase> result=new ArrayList<>();
        try(Connection c=DatabaseConnection.getInstance().getConnection();PreparedStatement s=c.prepareStatement(sql)){s.setInt(1,idChantier);try(ResultSet r=s.executeQuery()){while(r.next())result.add(map(r));}}
        return result;
    }
    public int compterParChantier(int idChantier)throws SQLException{try(Connection c=DatabaseConnection.getInstance().getConnection();PreparedStatement s=c.prepareStatement("SELECT COUNT(*) FROM phase WHERE id_chantier=?")){s.setInt(1,idChantier);try(ResultSet r=s.executeQuery()){r.next();return r.getInt(1);}}}
    public void ajouter(Phase p)throws SQLException{String q="INSERT INTO phase(id_chantier,nom,ordre,date_debut,date_fin_prevue,etat) VALUES(?,?,?,?,?,?)";try(Connection c=DatabaseConnection.getInstance().getConnection();PreparedStatement s=c.prepareStatement(q,Statement.RETURN_GENERATED_KEYS)){bind(s,p);s.executeUpdate();try(ResultSet k=s.getGeneratedKeys()){if(k.next())p.setIdPhase(k.getInt(1));}}}
    public boolean modifier(Phase p)throws SQLException{String q="UPDATE phase SET nom=?,ordre=?,date_debut=?,date_fin_prevue=?,etat=? WHERE id_phase=? AND id_chantier=?";try(Connection c=DatabaseConnection.getInstance().getConnection();PreparedStatement s=c.prepareStatement(q)){s.setString(1,p.getNom());s.setInt(2,p.getOrdre());date(s,3,p.getDateDebut());date(s,4,p.getDateFinPrevue());s.setString(5,p.getEtat());s.setInt(6,p.getIdPhase());s.setInt(7,p.getIdChantier());return s.executeUpdate()>0;}}
    public int compterTaches(int idPhase)throws SQLException{try(Connection c=DatabaseConnection.getInstance().getConnection();PreparedStatement s=c.prepareStatement("SELECT COUNT(*) FROM tache WHERE id_phase=?")){s.setInt(1,idPhase);try(ResultSet r=s.executeQuery()){r.next();return r.getInt(1);}}}
    public boolean supprimer(int idPhase)throws SQLException{try(Connection c=DatabaseConnection.getInstance().getConnection();PreparedStatement s=c.prepareStatement("DELETE FROM phase WHERE id_phase=?")){s.setInt(1,idPhase);return s.executeUpdate()>0;}}
    private void bind(PreparedStatement s,Phase p)throws SQLException{s.setInt(1,p.getIdChantier());s.setString(2,p.getNom());s.setInt(3,p.getOrdre());date(s,4,p.getDateDebut());date(s,5,p.getDateFinPrevue());s.setString(6,p.getEtat());}
    private void date(PreparedStatement s,int i,java.time.LocalDate d)throws SQLException{if(d==null)s.setNull(i,Types.DATE);else s.setDate(i,java.sql.Date.valueOf(d));}
    private Phase map(ResultSet r)throws SQLException{java.sql.Date a=r.getDate("date_debut"),b=r.getDate("date_fin_prevue");return new Phase(r.getInt("id_phase"),r.getInt("id_chantier"),r.getString("nom"),r.getInt("ordre"),a==null?null:a.toLocalDate(),b==null?null:b.toLocalDate(),r.getString("etat"));}
}

