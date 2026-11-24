package com.chantier.model;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class PhaseTacheModelTest {
    @Test void avancementPhaseVideEstZero(){assertEquals(0,new Phase().calculerAvancement());}
    @Test void avancementPhaseEstLaMoyenneDesTaches(){
        Phase p=new Phase();
        p.getTaches().add(tache(20,LocalDate.now().plusDays(2)));
        assertEquals(20,p.calculerAvancement());
        p.getTaches().add(tache(80,LocalDate.now().plusDays(2)));
        assertEquals(50,p.calculerAvancement());
    }
    @Test void uneTacheEnRetardEstSignaleeSaufSiElleEstTerminee(){
        Tache t=tache(40,LocalDate.now().minusDays(1));
        assertTrue(t.estEnRetard());
        t.setAvancement(100);
        assertFalse(t.estEnRetard());
        assertFalse(tache(20,LocalDate.now().plusDays(1)).estEnRetard());
    }
    private Tache tache(int avancement,LocalDate fin){
        Tache t=new Tache();t.setAvancement(avancement);t.setDateFinPrevue(fin);t.setStatut(avancement==100?"Terminée":"En cours");return t;
    }
}
