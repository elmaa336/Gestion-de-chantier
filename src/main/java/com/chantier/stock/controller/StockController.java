package com.chantier.stock.controller;

import com.chantier.service.MateriauService;
import com.chantier.stock.model.Choix;
import com.chantier.stock.model.Materiau;
import com.chantier.stock.model.MouvementStock;
import com.chantier.stock.model.TypeMouvement;
import com.chantier.stock.service.DepenseService;
import com.chantier.stock.service.StockService;
import com.chantier.util.DatabaseException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class StockController {
    private final MateriauService materiauService = new MateriauService();
    private final DepenseService depenseService = new DepenseService();
    private final StockService stockService = new StockService();

    public List<Materiau> lister() throws DatabaseException {
        return materiauService.lister();
    }

    public List<Choix> chantiers() throws DatabaseException {
        return depenseService.chantiers();
    }

    public int ajouter(String nom, String unite, String seuil, String prix) throws DatabaseException {
        return materiauService.ajouter(nom, unite, decimal(seuil, "Le seuil minimum"),
                decimal(prix, "Le prix unitaire"));
    }

    public void modifier(int id, String nom, String unite, String seuil, String prix)
            throws DatabaseException {
        materiauService.modifier(id, nom, unite, decimal(seuil, "Le seuil minimum"),
                decimal(prix, "Le prix unitaire"));
    }

    public void supprimer(int id) throws DatabaseException {
        materiauService.supprimer(id);
    }

    public Materiau mouvement(int idMateriau, String type, String quantite, String idChantier,
                              String idFournisseur, String idUser) throws DatabaseException {
        TypeMouvement typeMouvement;
        try {
            typeMouvement = TypeMouvement.valueOf(type == null ? "" : type.trim());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Le type de mouvement est invalide.", exception);
        }
        return stockService.enregistrer(
                idMateriau,
                entierOptionnel(idChantier, "Le chantier"),
                entierOptionnel(idFournisseur, "Le fournisseur"),
                entier(idUser, "L'utilisateur"),
                typeMouvement,
                decimal(quantite, "La quantité"),
                LocalDate.now()
        );
    }

    public List<MouvementStock> historique(int idMateriau) throws DatabaseException {
        return stockService.historique(idMateriau);
    }

    private BigDecimal decimal(String valeur, String champ) {
        try {
            return new BigDecimal(valeur == null ? "" : valeur.trim().replace(",", "."));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(champ + " doit être un nombre valide.", exception);
        }
    }

    private int entier(String valeur, String champ) {
        try {
            return Integer.parseInt(valeur == null ? "" : valeur.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(champ + " doit être un identifiant valide.", exception);
        }
    }

    private Integer entierOptionnel(String valeur, String champ) {
        return valeur == null || valeur.isBlank() ? null : entier(valeur, champ);
    }
}
