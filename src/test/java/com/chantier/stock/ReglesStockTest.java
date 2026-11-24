package com.chantier.stock;
import com.chantier.stock.model.TypeMouvement;
import com.chantier.stock.service.ReglesStock;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
class ReglesStockTest {
    @Test void entreeAjouteAuStock(){
        assertEquals(0,ReglesStock.stockApres(new BigDecimal("100"),new BigDecimal("20"),TypeMouvement.ENTREE).compareTo(new BigDecimal("120")));
    }
    @Test void sortieDiminueLeStock(){
        assertEquals(0,ReglesStock.stockApres(new BigDecimal("100"),new BigDecimal("30"),TypeMouvement.SORTIE).compareTo(new BigDecimal("70")));
    }
    @Test void sortieSuperieureAuStockRefusee(){
        assertThrows(IllegalArgumentException.class,()->ReglesStock.stockApres(new BigDecimal("10"),new BigDecimal("12"),TypeMouvement.SORTIE));
    }
    @Test void quantiteNulleRefusee(){
        assertThrows(IllegalArgumentException.class,()->ReglesStock.stockApres(BigDecimal.TEN,BigDecimal.ZERO,TypeMouvement.ENTREE));
    }
}
