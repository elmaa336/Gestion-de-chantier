package com.chantier.service;

import com.chantier.dao.TacheHistoriqueDAO;
import com.chantier.model.TacheHistorique;
import com.chantier.util.DatabaseException;

import java.util.List;
import java.util.Objects;

public class TacheHistoriqueService {
    private final TacheHistoriqueDAO historiqueDAO;

    public TacheHistoriqueService() {
        this(new TacheHistoriqueDAO());
    }

    public TacheHistoriqueService(TacheHistoriqueDAO historiqueDAO) {
        this.historiqueDAO = Objects.requireNonNull(historiqueDAO, "historiqueDAO");
    }

    public List<TacheHistorique> listerParTache(int idTache) throws DatabaseException {
        if (idTache <= 0) {
            throw new IllegalArgumentException("L'identifiant de la tâche doit être positif.");
        }
        return historiqueDAO.listerParTache(idTache);
    }
}
