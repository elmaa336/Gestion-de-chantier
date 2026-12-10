package com.chantier.stock;
import com.chantier.stock.model.Materiau;
import com.chantier.stock.service.StatistiquesStock;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class StatistiquesStockTest {
    private Materiau m(int id,String q,String seuil,String prix) {
        return new Materiau(id,"Matériau "+id,"sac",new BigDecimal(q),new BigDecimal(seuil),new BigDecimal(prix));
    }
    @Test void valeurUnitaire() { assertEquals(0,new BigDecimal("7500").compareTo(StatistiquesStock.valeur(m(1,"100","20","75")))); }
    @Test void valeurTotale() { assertEquals(0,new BigDecimal("7512.50").compareTo(StatistiquesStock.valeurTotale(List.of(m(1,"100","20","75"),m(2,"2.5","3","5"))))); }
    @Test void stockFaibleInclutSeuil() { assertEquals(2,StatistiquesStock.nombreFaibles(List.of(m(1,"20","20","75"),m(2,"0","20","75"),m(3,"21","20","75")))); }
    @Test void stockVide() { assertEquals(BigDecimal.ZERO,StatistiquesStock.valeurTotale(List.of())); assertEquals(0,StatistiquesStock.nombreFaibles(List.of())); }
}
