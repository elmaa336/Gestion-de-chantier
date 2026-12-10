package com.chantier.stock.service;

import com.chantier.stock.dao.JdbcMaterielDAO;
import com.chantier.stock.model.Materiel;
import com.chantier.util.DatabaseException;
import com.chantier.util.UserSession;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class MaterielService {
    private final JdbcMaterielDAO materielDAO;

    public MaterielService() {
        this(new JdbcMaterielDAO());
    }

    public MaterielService(JdbcMaterielDAO materielDAO) {
        this.materielDAO = Objects.requireNonNull(materielDAO, "materielDAO");
    }

    public List<Materiel> lister() throws DatabaseException {
        return materielDAO.lister();
    }

    public void ajouter(String nom, String reference, String etat) throws DatabaseException {
        valider(nom, reference, etat);
        materielDAO.ajouter(nom.trim(), reference.trim(), etat.trim());
    }

    public void modifier(int id, String nom, String reference, String etat) throws DatabaseException {
        requirePositive(id, "L'identifiant du matériel doit être positif.");
        valider(nom, reference, etat);
        materielDAO.modifier(id, nom.trim(), reference.trim(), etat.trim());
    }

    public void supprimer(int id) throws DatabaseException {
        UserSession.getInstance().requireAdmin();
        requirePositive(id, "L'identifiant du matériel doit être positif.");
        materielDAO.supprimer(id);
    }

    public void affecter(int idMateriel, int idChantier, LocalDate dateDebut) throws DatabaseException {
        requirePositive(idMateriel, "L'identifiant du matériel doit être positif.");
        requirePositive(idChantier, "L'identifiant du chantier doit être positif.");
        if (dateDebut == null) {
            throw new IllegalArgumentException("La date de début d'affectation est obligatoire.");
        }
        materielDAO.affecter(idMateriel, idChantier, dateDebut);
    }

    public void liberer(int idMateriel, LocalDate dateFin) throws DatabaseException {
        requirePositive(idMateriel, "L'identifiant du matériel doit être positif.");
        if (dateFin == null) {
            throw new IllegalArgumentException("La date de fin de libération est obligatoire.");
        }
        materielDAO.liberer(idMateriel, dateFin);
    }

    private void valider(String nom, String reference, String etat) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du matériel est obligatoire.");
        }
        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException("La référence du matériel est obligatoire.");
        }
        if (etat == null || etat.isBlank()) {
            throw new IllegalArgumentException("L'état du matériel est obligatoire.");
        }
    }

    private void requirePositive(int value, String message) {
        if (value <= 0) {
            throw new IllegalArgumentException(message);
        }
    }
}
