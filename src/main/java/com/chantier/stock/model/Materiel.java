package com.chantier.stock.model;
public record Materiel(int id, String nom, String reference, String etat, boolean disponible) {
    public Materiel {
        if (nom == null || nom.isBlank()) throw new IllegalArgumentException("Nom de matériel obligatoire.");
        if (reference == null || reference.isBlank()) throw new IllegalArgumentException("Référence obligatoire.");
        if (etat == null || etat.isBlank()) throw new IllegalArgumentException("État obligatoire.");
    }
    @Override public String toString() { return nom + " - " + reference; }
}
