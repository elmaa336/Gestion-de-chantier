package com.chantier.stock.service;
import java.math.BigDecimal;
import com.chantier.stock.model.TypeMouvement;
public final class ReglesStock {
    private ReglesStock() {}
    public static BigDecimal stockApres(BigDecimal disponible, BigDecimal quantite, TypeMouvement type) {
        if (disponible == null || quantite == null || type == null)
            throw new IllegalArgumentException("Valeurs manquantes pour le mouvement.");
        if (disponible.signum() < 0 || quantite.signum() <= 0)
            throw new IllegalArgumentException("Stock >= 0 et quantité > 0 requis.");
        if (type == TypeMouvement.SORTIE && quantite.compareTo(disponible) > 0)
            throw new IllegalArgumentException("Stock insuffisant : quantité disponible " + disponible);
        return type == TypeMouvement.ENTREE ? disponible.add(quantite) : disponible.subtract(quantite);
    }
}
