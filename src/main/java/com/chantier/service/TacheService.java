package com.chantier.service;

import com.chantier.dao.TacheDAO;
import com.chantier.model.Tache;
import com.chantier.util.DatabaseException;
import com.chantier.util.UserSession;

import java.util.List;
import java.util.Objects;

public class TacheService {
    private final TacheDAO tacheDAO;

    public TacheService() {
        this(new TacheDAO());
    }

    public TacheService(TacheDAO tacheDAO) {
        this.tacheDAO = Objects.requireNonNull(tacheDAO, "tacheDAO");
    }

    public List<Tache> listerParPhase(int idPhase) throws DatabaseException {
        requirePositive(idPhase, "L'identifiant de la phase doit être positif.");
        return tacheDAO.listerParPhase(idPhase);
    }

    public List<Tache> listerParChantier(int idChantier) throws DatabaseException {
        requirePositive(idChantier, "L'identifiant du chantier doit être positif.");
        return tacheDAO.listerParChantier(idChantier);
    }

    public int compterParChantier(int idChantier) throws DatabaseException {
        requirePositive(idChantier, "L'identifiant du chantier doit être positif.");
        return tacheDAO.compterParChantier(idChantier);
    }

    public void ajouter(Tache tache) throws DatabaseException {
        valider(tache, false);
        tacheDAO.ajouter(tache);
    }

    public boolean modifier(Tache tache) throws DatabaseException {
        valider(tache, true);
        return tacheDAO.modifier(tache);
    }

    public boolean modifierAvancement(Tache tache, Integer idUtilisateur, String commentaire)
            throws DatabaseException {
        valider(tache, true);
        if (idUtilisateur != null) {
            requirePositive(idUtilisateur, "L'identifiant de l'utilisateur doit être positif.");
        }
        return tacheDAO.modifierAvancement(tache, idUtilisateur, commentaire);
    }

    public boolean supprimer(int idTache) throws DatabaseException {
        UserSession.getInstance().requireAdmin();
        requirePositive(idTache, "L'identifiant de la tâche doit être positif.");
        return tacheDAO.supprimer(idTache);
    }

    private void valider(Tache tache, boolean modification) {
        if (tache == null) {
            throw new IllegalArgumentException("La tâche est obligatoire.");
        }
        if (modification) {
            requirePositive(tache.getIdTache(), "L'identifiant de la tâche doit être positif.");
        }
        requirePositive(tache.getIdPhase(), "La phase de la tâche est obligatoire.");
        if (tache.getTitre() == null || tache.getTitre().isBlank()) {
            throw new IllegalArgumentException("Le titre de la tâche est obligatoire.");
        }
        if (tache.getAvancement() < 0 || tache.getAvancement() > 100) {
            throw new IllegalArgumentException("L'avancement doit être compris entre 0 et 100.");
        }
        if (tache.getDateDebut() != null && tache.getDateFinPrevue() != null
                && tache.getDateFinPrevue().isBefore(tache.getDateDebut())) {
            throw new IllegalArgumentException("La date de fin prévue doit suivre la date de début.");
        }
    }

    private void requirePositive(int value, String message) {
        if (value <= 0) {
            throw new IllegalArgumentException(message);
        }
    }
}
