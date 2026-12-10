package com.chantier.stock.model;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
public record MouvementStock(int id, int idMateriau, Integer idChantier, Integer idFournisseur,
                            int idUser, TypeMouvement type, BigDecimal quantite, LocalDate date) {
    public MouvementStock {
        if (idMateriau <= 0 || idUser <= 0) throw new IllegalArgumentException("Matériau et utilisateur requis.");
        Objects.requireNonNull(type); Objects.requireNonNull(date); Objects.requireNonNull(quantite);
        if (quantite.signum() <= 0) throw new IllegalArgumentException("La quantité doit être positive.");
    }
}
