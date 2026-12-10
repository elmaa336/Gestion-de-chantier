package com.chantier.stock.controller;

import com.chantier.stock.model.Materiel;
import com.chantier.stock.service.MaterielService;
import com.chantier.util.DatabaseException;

import java.time.LocalDate;
import java.util.List;

public class MaterielController {
    private final MaterielService materielService = new MaterielService();

    public List<Materiel> lister() throws DatabaseException {
        return materielService.lister();
    }

    public void ajouter(String nom, String reference, String etat) throws DatabaseException {
        materielService.ajouter(nom, reference, etat);
    }

    public void modifier(int id, String nom, String reference, String etat) throws DatabaseException {
        materielService.modifier(id, nom, reference, etat);
    }

    public void supprimer(int id) throws DatabaseException {
        materielService.supprimer(id);
    }

    public void affecter(int idMateriel, int idChantier) throws DatabaseException {
        materielService.affecter(idMateriel, idChantier, LocalDate.now());
    }

    public void liberer(int idMateriel) throws DatabaseException {
        materielService.liberer(idMateriel, LocalDate.now());
    }
}
