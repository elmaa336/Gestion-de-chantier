package com.chantier.service;

import com.chantier.dao.AffectationDAO;
import com.chantier.util.DatabaseException;

import java.util.Objects;

public class AffectationService {
    private final AffectationDAO affectationDAO;

    public AffectationService() {
        this(new AffectationDAO());
    }

    public AffectationService(AffectationDAO affectationDAO) {
        this.affectationDAO = Objects.requireNonNull(affectationDAO, "affectationDAO");
    }

    public boolean affecterOuvrier(int idOuvrier, int idChantier) throws DatabaseException {
        requirePositive(idOuvrier, "L'identifiant de l'ouvrier doit être positif.");
        requirePositive(idChantier, "L'identifiant du chantier doit être positif.");
        return affectationDAO.affecterOuvrier(idOuvrier, idChantier);
    }

    private void requirePositive(int value, String message) {
        if (value <= 0) {
            throw new IllegalArgumentException(message);
        }
    }
}
