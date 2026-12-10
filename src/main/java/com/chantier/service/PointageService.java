package com.chantier.service;

import com.chantier.dao.PointageDAO;
import com.chantier.model.Ouvrier;
import com.chantier.model.Pointage;
import com.chantier.util.DatabaseException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class PointageService {
    private final PointageDAO pointageDAO;
    private final OuvrierService ouvrierService;

    public PointageService() {
        this(new PointageDAO(), new OuvrierService());
    }

    public PointageService(PointageDAO pointageDAO, OuvrierService ouvrierService) {
        this.pointageDAO = Objects.requireNonNull(pointageDAO, "pointageDAO");
        this.ouvrierService = Objects.requireNonNull(ouvrierService, "ouvrierService");
    }

    public List<Ouvrier> listerOuvriers() throws DatabaseException {
        return ouvrierService.afficherTous();
    }

    public List<Integer> listerIdsChantiers() throws DatabaseException {
        return pointageDAO.afficherIdsChantiers();
    }

    public List<Pointage> afficherTous() throws DatabaseException {
        return pointageDAO.afficherTous();
    }

    public boolean ajouter(Pointage pointage) throws DatabaseException {
        valider(pointage, false);
        return pointageDAO.ajouter(pointage);
    }

    public boolean modifier(Pointage pointage) throws DatabaseException {
        valider(pointage, true);
        return pointageDAO.modifier(pointage);
    }

    public boolean supprimer(int idPointage) throws DatabaseException {
        requirePositive(idPointage, "L'identifiant du pointage doit être positif.");
        return pointageDAO.supprimer(idPointage);
    }

    private void valider(Pointage pointage, boolean modification) {
        if (pointage == null) {
            throw new IllegalArgumentException("Le pointage est obligatoire.");
        }
        if (modification) {
            requirePositive(pointage.getIdPointage(), "L'identifiant du pointage doit être positif.");
        }
        requirePositive(pointage.getIdOuvrier(), "L'ouvrier est obligatoire.");
        requirePositive(pointage.getIdChantier(), "Le chantier est obligatoire.");
        requirePositive(pointage.getIdUser(), "L'utilisateur est obligatoire.");
        if (pointage.getDatePointage() == null
                || pointage.getDatePointage().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La date du pointage est invalide.");
        }
        if (!"Present".equals(pointage.getStatut()) && !"Absent".equals(pointage.getStatut())) {
            throw new IllegalArgumentException("Le statut du pointage est invalide.");
        }
        BigDecimal heures = pointage.getHeures();
        if (heures == null || heures.compareTo(BigDecimal.ZERO) < 0
                || heures.compareTo(new BigDecimal("24")) > 0) {
            throw new IllegalArgumentException("Les heures doivent être comprises entre 0 et 24.");
        }
        if ("Absent".equals(pointage.getStatut()) && heures.compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalArgumentException("Un ouvrier absent doit avoir 0 heure.");
        }
    }

    private void requirePositive(int value, String message) {
        if (value <= 0) {
            throw new IllegalArgumentException(message);
        }
    }
}
