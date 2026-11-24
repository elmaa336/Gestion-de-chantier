package com.chantier.stock;
/** Vérification pure Java sans Maven/JUnit pour vérifier la logique localement. */
import com.chantier.stock.model.*;
import com.chantier.stock.service.ReglesStock;
import java.math.BigDecimal;
public class SmokeCheck {
    public static void main(String[] args){
        BigDecimal s=ReglesStock.stockApres(new BigDecimal("100"),new BigDecimal("30"),TypeMouvement.SORTIE);
        if(s.compareTo(new BigDecimal("70"))!=0)throw new AssertionError("Stock incorrect");
        boolean refuse=false;
        try{ReglesStock.stockApres(s,new BigDecimal("80"),TypeMouvement.SORTIE);}
        catch(IllegalArgumentException e){refuse=true;}
        if(!refuse)throw new AssertionError("Sortie invalide non refusée");
        Budget b=new Budget(new BigDecimal("100000"),new BigDecimal("75000"));
        if(b.restant().compareTo(new BigDecimal("25000"))!=0)throw new AssertionError("Budget incorrect");
        System.out.println("OK : sortie, stock insuffisant et calcul budgétaire validés (sans MySQL).");
    }
}
