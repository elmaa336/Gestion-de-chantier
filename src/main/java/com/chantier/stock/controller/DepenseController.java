package com.chantier.stock.controller;

import com.chantier.stock.model.Budget;
import com.chantier.stock.model.Choix;
import com.chantier.stock.model.Depense;
import com.chantier.stock.service.DepenseService;
import com.chantier.util.DatabaseException;

import java.time.LocalDate;
import java.util.List;

public class DepenseController {
    private final DepenseService depenseService = new DepenseService();

    public List<Choix> chantiers() throws DatabaseException {
        return depenseService.chantiers();
    }

    public List<Choix> categories() throws DatabaseException {
        return depenseService.categories();
    }

    public List<Depense> lister(int idChantier) throws DatabaseException {
        return depenseService.lister(idChantier);
    }

    public Budget budget(int idChantier) throws DatabaseException {
        return depenseService.budget(idChantier);
    }

    public void ajouter(Depense depense) throws DatabaseException {
        depenseService.ajouter(depense);
    }

    public void modifier(Depense depense) throws DatabaseException {
        depenseService.modifier(depense);
    }

    public void supprimer(int id) throws DatabaseException {
        depenseService.supprimer(id);
    }

    public Depense creer(int id, int idChantier, int idCategorie, int idUser,
                         String libelle, String montant, LocalDate date) {
        return depenseService.creer(id, idChantier, idCategorie, idUser, libelle, montant, date);
    }
}
