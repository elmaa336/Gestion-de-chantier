package com.chantier.service;

import com.chantier.dao.OuvrierDAO;
import com.chantier.model.Ouvrier;
import com.chantier.model.Qualification;
import com.chantier.util.DatabaseException;
import com.chantier.util.UserSession;

import java.util.List;
import java.util.Objects;

public class OuvrierService {
    private final OuvrierDAO ouvrierDAO;

    public OuvrierService() {
        this(new OuvrierDAO());
    }

    public OuvrierService(OuvrierDAO ouvrierDAO) {
        this.ouvrierDAO = Objects.requireNonNull(ouvrierDAO, "ouvrierDAO");
    }

    public List<Ouvrier> afficherTous() throws DatabaseException {
        return ouvrierDAO.afficherTous();
    }

    public List<Qualification> listerQualifications() throws DatabaseException {
        return ouvrierDAO.listerQualifications();
    }

    public List<Ouvrier> rechercherAvecFiltres(
            String recherche,
            int idQualification,
            boolean disponiblesSeulement,
            int idChantier,
            double tauxPresenceMinimum
    ) throws DatabaseException {
        if (idQualification < 0) {
            throw new IllegalArgumentException("La qualification sélectionnée est invalide.");
        }
        if (idChantier < 0) {
            throw new IllegalArgumentException("L'identifiant du chantier doit être positif.");
        }
        if (tauxPresenceMinimum != -1
                && (!Double.isFinite(tauxPresenceMinimum)
                || tauxPresenceMinimum < 0
                || tauxPresenceMinimum > 100)) {
            throw new IllegalArgumentException("Le taux de présence doit être compris entre 0 et 100.");
        }
        return ouvrierDAO.rechercherAvecFiltres(
                recherche, idQualification, disponiblesSeulement,
                idChantier, tauxPresenceMinimum);
    }

    public boolean ajouter(Ouvrier ouvrier) throws DatabaseException {
        valider(ouvrier, false);
        return ouvrierDAO.ajouter(ouvrier);
    }

    public boolean modifier(Ouvrier ouvrier) throws DatabaseException {
        valider(ouvrier, true);
        return ouvrierDAO.modifier(ouvrier);
    }

    public boolean supprimer(int idOuvrier) throws DatabaseException {
        UserSession.getInstance().requireAdmin();
        requirePositive(idOuvrier, "L'identifiant de l'ouvrier doit être positif.");
        return ouvrierDAO.supprimer(idOuvrier);
    }

    private void valider(Ouvrier ouvrier, boolean modification) {
        if (ouvrier == null) {
            throw new IllegalArgumentException("Les informations de l'ouvrier sont obligatoires.");
        }
        if (modification) {
            requirePositive(ouvrier.getIdOuvrier(), "L'identifiant de l'ouvrier doit être positif.");
        }
        requireText(ouvrier.getNom(), "Le nom de l'ouvrier est obligatoire.");
        requireText(ouvrier.getPrenom(), "Le prénom de l'ouvrier est obligatoire.");
        requireText(ouvrier.getCin(), "Le CIN de l'ouvrier est obligatoire.");
        requireText(ouvrier.getTelephone(), "Le téléphone de l'ouvrier est obligatoire.");
        if (!Double.isFinite(ouvrier.getSalaireJour()) || ouvrier.getSalaireJour() < 0) {
            throw new IllegalArgumentException("Le salaire journalier doit être un nombre positif ou nul.");
        }
        requirePositive(ouvrier.getIdQualification(), "La qualification de l'ouvrier est obligatoire.");
    }

    private void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

    private void requirePositive(int value, String message) {
        if (value <= 0) {
            throw new IllegalArgumentException(message);
        }
    }
}
