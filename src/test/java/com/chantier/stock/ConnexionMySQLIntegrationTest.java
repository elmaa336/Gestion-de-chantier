package com.chantier.stock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.sql.*;
import static org.junit.jupiter.api.Assertions.*;
/** Test d'intégration facultatif : JAMAIS lancer sur la base réelle du groupe. */
class ConnexionMySQLIntegrationTest {
    @Test
    @EnabledIfEnvironmentVariable(named="CHAIMA_INTEGRATION",matches="true")
    void insertionLectureMateriauPuisRollback() throws Exception {
        String url=System.getenv("CHAIMA_TEST_DB_URL");
        assertNotNull(url,"Définir CHAIMA_TEST_DB_URL vers une base de test séparée.");
        assertTrue(url.contains("_test"),"La base de test doit contenir '_test' dans son URL.");
        try(Connection c=DriverManager.getConnection(url,
                System.getenv().getOrDefault("DB_USER","root"),System.getenv().getOrDefault("DB_PASSWORD",""))){
            c.setAutoCommit(false);
            try{
                int id;
                try(PreparedStatement ps=c.prepareStatement(
                        "INSERT INTO materiau(nom,unite,quantite_stock,seuil_minimum,prix_unitaire) VALUES(?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)){
                    ps.setString(1,"TEST_JUNIT_Stock");ps.setString(2,"sac");
                    ps.setInt(3,0);ps.setInt(4,5);ps.setInt(5,20);ps.executeUpdate();
                    try(ResultSet keys=ps.getGeneratedKeys()){assertTrue(keys.next());id=keys.getInt(1);}
                }
                try(PreparedStatement ps=c.prepareStatement("SELECT nom FROM materiau WHERE id_materiau=?")){
                    ps.setInt(1,id);
                    try(ResultSet rs=ps.executeQuery()){assertTrue(rs.next());assertEquals("TEST_JUNIT_Stock",rs.getString(1));}
                }
            }finally{c.rollback();}
        }
    }
}
