package com.chantier.service;

import com.chantier.dao.PhaseDAO;
import com.chantier.model.Phase;
import com.chantier.util.DatabaseException;
import com.chantier.util.UserSession;

import java.util.List;
import java.util.Objects;

public class PhaseService {
    private final PhaseDAO phaseDAO;

    public PhaseService() {
        this(new PhaseDAO());
    }

    public PhaseService(PhaseDAO phaseDAO) {
        this.phaseDAO = Objects.requireNonNull(phaseDAO, "phaseDAO");
    }

    public List<Phase> listerParChantier(int idChantier) throws DatabaseException {
        requirePositive(idChantier, "L'identifiant du chantier doit être positif.");
        return phaseDAO.listerParChantier(idChantier);
    }

    public int compterParChantier(int idChantier) throws DatabaseException {
        requirePositive(idChantier, "L'identifiant du chantier doit être positif.");
        return phaseDAO.compterParChantier(idChantier);
    }

    public int compterTaches(int idPhase) throws DatabaseException {
        requirePositive(idPhase, "L'identifiant de la phase doit être positif.");
        return phaseDAO.compterTaches(idPhase);
    }

    public void ajouter(Phase phase) throws DatabaseException {
        valider(phase, false);
        phaseDAO.ajouter(phase);
    }

    public boolean modifier(Phase phase) throws DatabaseException {
        valider(phase, true);
        return phaseDAO.modifier(phase);
    }

    public boolean supprimer(int idPhase) throws DatabaseException {
        UserSession.getInstance().requireAdmin();
        requirePositive(idPhase, "L'identifiant de la phase doit être positif.");
        return phaseDAO.supprimer(idPhase);
    }

    private void valider(Phase phase, boolean modification) {
        if (phase == null) {
            throw new IllegalArgumentException("La phase est obligatoire.");
        }
        if (modification) {
            requirePositive(phase.getIdPhase(), "L'identifiant de la phase doit être positif.");
        }
        requirePositive(phase.getIdChantier(), "Le chantier de la phase est obligatoire.");
        if (phase.getNom() == null || phase.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom de la phase est obligatoire.");
        }
        if (phase.getOrdre() <= 0) {
            throw new IllegalArgumentException("L'ordre de la phase doit être positif.");
        }
        if (phase.getDateDebut() != null && phase.getDateFinPrevue() != null
                && phase.getDateFinPrevue().isBefore(phase.getDateDebut())) {
            throw new IllegalArgumentException("La date de fin prévue doit suivre la date de début.");
        }
    }

    private void requirePositive(int value, String message) {
        if (value <= 0) {
            throw new IllegalArgumentException(message);
        }
    }
}
