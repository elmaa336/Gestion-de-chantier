package com.chantier.stock.service;

import com.chantier.stock.model.Depense;
import com.chantier.stock.model.Materiau;
import com.chantier.stock.model.Materiel;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Locale;
import java.util.function.Predicate;

/** Filtres multicriteres sans dependance JavaFX, testables sans MySQL. */
public final class FiltresStock {
    private FiltresStock() { }

    public static Predicate<Materiau> materiaux(String texte, String unite, String statut) {
        String recherche = normaliser(texte);
        return m -> {
            boolean texteValide = contient(recherche, m.nom(), m.unite(),
                    String.valueOf(m.id()), m.prixUnitaire().toPlainString());
            boolean uniteValide = unite == null || "Toutes les unités".equals(unite)
                    || m.unite().equalsIgnoreCase(unite);
            boolean statutValide = switch (statut == null ? "Tous les stocks" : statut) {
                case "Stock faible" -> m.sousSeuil();
                case "Stock normal" -> !m.sousSeuil();
                default -> true;
            };
            return texteValide && uniteValide && statutValide;
        };
    }

    public static Predicate<Materiel> materiels(String texte, String disponibilite) {
        String recherche = normaliser(texte);
        return m -> {
            boolean texteValide = contient(recherche, m.nom(), m.reference(), m.etat());
            boolean dispoValide = switch (disponibilite == null ? "Tous les matériels" : disponibilite) {
                case "Disponibles" -> m.disponible();
                case "Indisponibles" -> !m.disponible();
                default -> true;
            };
            return texteValide && dispoValide;
        };
    }

    public static Predicate<Depense> depenses(String texte, Integer idCategorie,
                                               LocalDate dateDebut, LocalDate dateFin) {
        String recherche = normaliser(texte);
        return d -> {
            if (dateDebut != null && dateFin != null && dateDebut.isAfter(dateFin)) return false;
            return contient(recherche, d.libelle(), String.valueOf(d.idCategorie()),
                    d.date().toString(), d.montant().toPlainString())
                && (idCategorie == null || idCategorie == 0 || d.idCategorie() == idCategorie)
                && (dateDebut == null || !d.date().isBefore(dateDebut))
                && (dateFin == null || !d.date().isAfter(dateFin));
        };
    }

    private static boolean contient(String recherche, String... valeurs) {
        if (recherche.isEmpty()) return true;
        for (String valeur : valeurs) {
            if (valeur != null && normaliser(valeur).contains(recherche)) return true;
        }
        return false;
    }

    /** Ignore accents, casse et espaces en trop. */
    private static String normaliser(String valeur) {
        if (valeur == null) return "";
        String sansAccents = Normalizer.normalize(valeur.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return sansAccents.toLowerCase(Locale.ROOT);
    }
}
