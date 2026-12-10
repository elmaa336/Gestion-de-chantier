package com.chantier.service;

import com.chantier.dao.ChantierDAO;
import com.chantier.model.Chantier;
import com.chantier.util.DatabaseException;
import com.chantier.util.UserSession;

import java.util.List;
import java.util.Objects;

public class ChantierService {
    private final ChantierDAO chantierDAO;

    public ChantierService() {
        this(new ChantierDAO());
    }

    public ChantierService(ChantierDAO chantierDAO) {
        this.chantierDAO = Objects.requireNonNull(chantierDAO, "chantierDAO");
    }

    public List<Chantier> listerTous() throws DatabaseException {
        return chantierDAO.listerTous();
    }

    public Chantier trouverParId(int idChantier) throws DatabaseException {
        requirePositive(idChantier, "L'identifiant du chantier doit être positif.");
        return chantierDAO.trouverParId(idChantier);
    }

    public int ajouter(Chantier chantier) throws DatabaseException {
        valider(chantier, false);
        return chantierDAO.ajouter(chantier);
    }

    public boolean modifier(Chantier chantier) throws DatabaseException {
        valider(chantier, true);
        return chantierDAO.modifier(chantier);
    }

    public boolean supprimer(int idChantier) throws DatabaseException {
        UserSession.getInstance().requireAdmin();
        requirePositive(idChantier, "L'identifiant du chantier doit être positif.");
        return chantierDAO.supprimer(idChantier);
    }

    private void valider(Chantier chantier, boolean modification) {
        if (chantier == null) {
            throw new IllegalArgumentException("Le chantier est obligatoire.");
        }
        if (modification) {
            requirePositive(chantier.getIdChantier(), "L'identifiant du chantier doit être positif.");
        }
        if (chantier.getNom() == null || chantier.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom du chantier est obligatoire.");
        }
        if (chantier.getBudgetPrevisionnel() != null
                && chantier.getBudgetPrevisionnel().signum() < 0) {
            throw new IllegalArgumentException("Le budget prévisionnel ne peut pas être négatif.");
        }
        if (chantier.getDateDebut() != null && chantier.getDateFinPrevue() != null
                && chantier.getDateFinPrevue().isBefore(chantier.getDateDebut())) {
            throw new IllegalArgumentException("La date de fin prévue doit suivre la date de début.");
        }
    }

    private void requirePositive(int value, String message) {
        if (value <= 0) {
            throw new IllegalArgumentException(message);
        }
    }
}
