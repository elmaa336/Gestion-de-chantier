package com.chantier.service;

import com.chantier.stock.dao.JdbcMateriauDAO;
import com.chantier.stock.model.Materiau;
import com.chantier.util.DatabaseException;
import com.chantier.util.UserSession;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class MateriauService {
    private final JdbcMateriauDAO materiauDAO;

    public MateriauService() {
        this(new JdbcMateriauDAO());
    }

    public MateriauService(JdbcMateriauDAO materiauDAO) {
        this.materiauDAO = Objects.requireNonNull(materiauDAO, "materiauDAO");
    }

    public List<Materiau> lister() throws DatabaseException {
        return materiauDAO.lister();
    }

    public Optional<Materiau> trouver(int id) throws DatabaseException {
        requirePositive(id);
        return materiauDAO.trouver(id);
    }

    public int ajouter(String nom, String unite, BigDecimal seuil, BigDecimal prix) throws DatabaseException {
        valider(nom, unite, seuil, prix);
        return materiauDAO.ajouter(nom.trim(), unite.trim(), seuil, prix);
    }

    public boolean modifier(int id, String nom, String unite, BigDecimal seuil, BigDecimal prix)
            throws DatabaseException {
        requirePositive(id);
        valider(nom, unite, seuil, prix);
        return materiauDAO.modifier(id, nom.trim(), unite.trim(), seuil, prix);
    }

    public boolean supprimer(int id) throws DatabaseException {
        UserSession.getInstance().requireAdmin();
        requirePositive(id);
        return materiauDAO.supprimer(id);
    }

    private void valider(String nom, String unite, BigDecimal seuil, BigDecimal prix) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du matériau est obligatoire.");
        }
        if (unite == null || unite.isBlank()) {
            throw new IllegalArgumentException("L'unité du matériau est obligatoire.");
        }
        if (seuil == null || prix == null) {
            throw new IllegalArgumentException("Le seuil minimum et le prix unitaire sont obligatoires.");
        }
        if (seuil.signum() < 0 || prix.signum() < 0) {
            throw new IllegalArgumentException("Le seuil minimum et le prix unitaire ne peuvent pas être négatifs.");
        }
    }

    private void requirePositive(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("L'identifiant du matériau doit être positif.");
        }
    }
}
