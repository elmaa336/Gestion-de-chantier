package com.chantier.stock;
import com.chantier.stock.model.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
class BudgetTest {
    @Test void budgetRestantCorrect(){
        Budget b=new Budget(new BigDecimal("100000"),new BigDecimal("75000"));
        assertEquals(0,b.restant().compareTo(new BigDecimal("25000")));
        assertFalse(b.depasse());
    }
    @Test void budgetDepasseDetecte(){
        Budget b=new Budget(new BigDecimal("10000"),new BigDecimal("10500"));
        assertEquals(0,b.restant().compareTo(new BigDecimal("-500")));
        assertTrue(b.depasse());
    }
    @Test void seuilStock(){
        Materiau m=new Materiau(1,"Sable","m3",new BigDecimal("8"),new BigDecimal("10"),new BigDecimal("180"));
        assertTrue(m.sousSeuil());
    }
    @Test void depenseNegativeRefusee(){
        assertThrows(IllegalArgumentException.class,()->new Depense(0,1,1,null,1,"Test",new BigDecimal("-1"),java.time.LocalDate.now(),null));
    }
}
