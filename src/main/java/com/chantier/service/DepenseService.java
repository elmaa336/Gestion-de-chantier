package com.chantier.service;

import com.chantier.dao.DepenseDAO;
import com.chantier.model.Depense;
import com.chantier.util.DatabaseException;
import com.chantier.util.UserSession;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public class DepenseService {
    private final DepenseDAO depenseDAO;

    public DepenseService() {
        this(new DepenseDAO());
    }

    public DepenseService(DepenseDAO depenseDAO) {
        this.depenseDAO = Objects.requireNonNull(depenseDAO, "depenseDAO");
    }

    public List<Depense> afficherToutes() throws DatabaseException {
        return depenseDAO.afficherToutes();
    }

    public List<Depense> afficherParChantier(int idChantier) throws DatabaseException {
        requirePositive(idChantier, "L'identifiant du chantier doit être positif.");
        return depenseDAO.afficherParChantier(idChantier);
    }

    public boolean ajouter(Depense depense, int idUser) throws DatabaseException {
        valider(depense);
        requirePositive(idUser, "L'identifiant de l'utilisateur doit être positif.");
        boolean ok = depenseDAO.ajouter(depense, idUser);
        if (ok) {
            com.chantier.util.BusEvenementsDonnees.getInstance()
                    .notifier(com.chantier.util.BusEvenementsDonnees.TypeEvenement.DEPENSE);
        }
        return ok;
    }

    public boolean modifier(Depense depense) throws DatabaseException {
        valider(depense);
        requirePositive(depense.getIdDepense(), "L'identifiant de la dépense doit être positif.");
        boolean ok = depenseDAO.modifier(depense);
        if (ok) {
            com.chantier.util.BusEvenementsDonnees.getInstance()
                    .notifier(com.chantier.util.BusEvenementsDonnees.TypeEvenement.DEPENSE);
        }
        return ok;
    }

    public boolean supprimer(int idDepense) throws DatabaseException {
        UserSession.getInstance().requireAdmin();
        requirePositive(idDepense, "L'identifiant de la dépense doit être positif.");
        boolean ok = depenseDAO.supprimer(idDepense);
        if (ok) {
            com.chantier.util.BusEvenementsDonnees.getInstance()
                    .notifier(com.chantier.util.BusEvenementsDonnees.TypeEvenement.DEPENSE);
        }
        return ok;
    }

    private void valider(Depense depense) {
        if (depense == null) {
            throw new IllegalArgumentException("Les informations de la dépense sont obligatoires.");
        }
        requirePositive(depense.getIdChantier(), "Le chantier est obligatoire.");
        requirePositive(depense.getIdCategorie(), "La catégorie de dépense est obligatoire.");
        requirePositive(depense.getIdUser(), "L'utilisateur est obligatoire.");
        if (depense.getLibelle() == null || depense.getLibelle().isBlank()) {
            throw new IllegalArgumentException("Le libellé de la dépense est obligatoire.");
        }
        BigDecimal montant = depense.getMontant();
        if (montant == null || montant.signum() <= 0) {
            throw new IllegalArgumentException("Le montant doit être strictement positif.");
        }
        if (depense.getDateDepense() == null) {
            throw new IllegalArgumentException("La date de la dépense est obligatoire.");
        }
    }

    private void requirePositive(int value, String message) {
        if (value <= 0) {
            throw new IllegalArgumentException(message);
        }
    }
}
