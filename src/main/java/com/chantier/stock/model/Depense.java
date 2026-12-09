package com.chantier.stock.model;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
public record Depense(int id, int idChantier, int idCategorie, Integer idFournisseur, int idUser,
                      String libelle, BigDecimal montant, LocalDate date, String refFacture) {
    public Depense {
        if (idChantier <= 0 || idCategorie <= 0 || idUser <= 0)
            throw new IllegalArgumentException("Chantier, catégorie et utilisateur sont requis.");
        if (libelle == null || libelle.isBlank()) throw new IllegalArgumentException("Libellé obligatoire.");
        Objects.requireNonNull(montant); Objects.requireNonNull(date);
        if (montant.signum() <= 0) throw new IllegalArgumentException("Montant strictement positif requis.");
    }
}
