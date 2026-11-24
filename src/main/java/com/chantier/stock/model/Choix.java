package com.chantier.stock.model;
/** Valeur pour les listes déroulantes JavaFX : chantier et catégorie. */
public record Choix(int id, String libelle) {
    @Override public String toString() { return libelle; }
}
