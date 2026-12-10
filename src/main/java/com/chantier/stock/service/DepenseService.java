package com.chantier.stock.service;

import com.chantier.stock.dao.JdbcDepenseDAO;
import com.chantier.stock.model.Budget;
import com.chantier.stock.model.Choix;
import com.chantier.stock.model.Depense;
import com.chantier.util.DatabaseException;
import com.chantier.util.UserSession;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class DepenseService {
    private final JdbcDepenseDAO depenseDAO;

    public DepenseService() {
        this(new JdbcDepenseDAO());
    }

    public DepenseService(JdbcDepenseDAO depenseDAO) {
        this.depenseDAO = Objects.requireNonNull(depenseDAO, "depenseDAO");
    }

    public List<Choix> chantiers() throws DatabaseException {
        return depenseDAO.chantiers();
    }

    public List<Choix> categories() throws DatabaseException {
        return depenseDAO.categories();
    }

    public List<Depense> lister(int idChantier) throws DatabaseException {
        requirePositive(idChantier, "L'identifiant du chantier doit être positif.");
        return depenseDAO.listerParChantier(idChantier);
    }

    public Budget budget(int idChantier) throws DatabaseException {
        requirePositive(idChantier, "L'identifiant du chantier doit être positif.");
        return depenseDAO.budget(idChantier);
    }

    public void ajouter(Depense depense) throws DatabaseException {
        valider(depense, false);
        depenseDAO.ajouter(depense);
    }

    public void modifier(Depense depense) throws DatabaseException {
        valider(depense, true);
        depenseDAO.modifier(depense);
    }

    public void supprimer(int id) throws DatabaseException {
        UserSession.getInstance().requireAdmin();
        requirePositive(id, "L'identifiant de la dépense doit être positif.");
        depenseDAO.supprimer(id);
    }

    public Depense creer(int id, int idChantier, int idCategorie, int idUser,
                         String libelle, String montant, LocalDate date) {
        BigDecimal montantSaisi;
        try {
            montantSaisi = new BigDecimal(montant == null ? "" : montant.trim().replace(",", "."));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Le montant doit être un nombre valide.", exception);
        }
        return new Depense(id, idChantier, idCategorie, null, idUser, libelle, montantSaisi, date, null);
    }

    private void valider(Depense depense, boolean modification) {
        if (depense == null) {
            throw new IllegalArgumentException("Les informations de la dépense sont obligatoires.");
        }
        if (modification) {
            requirePositive(depense.id(), "L'identifiant de la dépense doit être positif.");
        }
        requirePositive(depense.idChantier(), "Le chantier est obligatoire.");
        requirePositive(depense.idCategorie(), "La catégorie de dépense est obligatoire.");
        requirePositive(depense.idUser(), "L'utilisateur est obligatoire.");
        if (depense.libelle() == null || depense.libelle().isBlank()) {
            throw new IllegalArgumentException("Le libellé de la dépense est obligatoire.");
        }
        if (depense.montant() == null || depense.montant().signum() <= 0) {
            throw new IllegalArgumentException("Le montant doit être strictement positif.");
        }
        if (depense.date() == null) {
            throw new IllegalArgumentException("La date de la dépense est obligatoire.");
        }
    }

    private void requirePositive(int value, String message) {
        if (value <= 0) {
            throw new IllegalArgumentException(message);
        }
    }
}
