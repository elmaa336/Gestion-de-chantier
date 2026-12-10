
package com.chantier.dao;

import com.chantier.model.Depense;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DepenseDAO {

    private static final Logger LOGGER =
            Logger.getLogger(DepenseDAO.class.getName());

    private final Connection connexion;

    public DepenseDAO(Connection connexion) {
        if (connexion == null) {
            throw new IllegalArgumentException(
                    "La connexion à la base de données est obligatoire."
            );
        }
        this.connexion = connexion;
    }

    // 1. Ajouter une dépense
    public boolean ajouter(Depense depense, int idUser) {

        String sql = """
            INSERT INTO depense
            (id_chantier, id_categorie, id_fournisseur,
             id_user, libelle, montant, date_depense, ref_facture)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = connexion.prepareStatement(sql)) {

            ps.setInt(1, depense.getIdChantier());
            ps.setInt(2, depense.getIdCategorie());

            if (depense.getIdFournisseur() == null) {
                ps.setNull(3, Types.INTEGER);
            } else {
                ps.setInt(3, depense.getIdFournisseur());
            }

            ps.setInt(4, idUser);
            ps.setString(5, depense.getLibelle());
            ps.setBigDecimal(6, depense.getMontant());
            ps.setDate(7, Date.valueOf(depense.getDateDepense()));
            ps.setString(8, depense.getRefFacture());

            return ps.executeUpdate() == 1;

        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE,
                    "Erreur lors de l'ajout d'une dépense", e);
            return false;
        }
    }

    // 2. Afficher toutes les dépenses
    public List<Depense> afficherToutes() {

        List<Depense> liste = new ArrayList<>();

        String sql = """
            SELECT id_depense, id_chantier, id_categorie,
                   id_fournisseur, id_user, libelle,
                   montant, date_depense, ref_facture
            FROM depense
            ORDER BY date_depense DESC, id_depense DESC
            """;

        try (PreparedStatement ps = connexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                liste.add(convertirDepense(rs));
            }

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE,
                    "Erreur lors de l'affichage des dépenses", e);
        }

        return liste;
    }

    // 3. Afficher les dépenses par chantier
    public List<Depense> afficherParChantier(int idChantier) {

        List<Depense> liste = new ArrayList<>();

        String sql = """
            SELECT id_depense, id_chantier, id_categorie,
                   id_fournisseur, id_user, libelle,
                   montant, date_depense, ref_facture
            FROM depense
            WHERE id_chantier = ?
            ORDER BY date_depense DESC, id_depense DESC
            """;

        try (PreparedStatement ps = connexion.prepareStatement(sql)) {

            ps.setInt(1, idChantier);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(convertirDepense(rs));
                }
            }

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE,
                    "Erreur lors de la recherche des dépenses par chantier", e);
        }

        return liste;
    }

    // 4. Convertir une ligne SQL en objet Depense
    private Depense convertirDepense(ResultSet rs) throws SQLException {

        Depense d = new Depense();

        d.setIdDepense(rs.getInt("id_depense"));
        d.setIdChantier(rs.getInt("id_chantier"));
        d.setIdCategorie(rs.getInt("id_categorie"));

        int fournisseur = rs.getInt("id_fournisseur");
        d.setIdFournisseur(rs.wasNull() ? null : fournisseur);

        d.setIdUser(rs.getInt("id_user"));
        d.setLibelle(rs.getString("libelle"));
        d.setMontant(rs.getBigDecimal("montant"));

        Date date = rs.getDate("date_depense");
        d.setDateDepense(date == null ? null : date.toLocalDate());

        d.setRefFacture(rs.getString("ref_facture"));

        return d;
    }

    // 5. Modifier une dépense
    public boolean modifier(Depense depense) {

        String sql = """
            UPDATE depense
            SET id_chantier = ?,
                id_categorie = ?,
                id_fournisseur = ?,
                libelle = ?,
                montant = ?,
                date_depense = ?,
                ref_facture = ?
            WHERE id_depense = ?
            """;

        try (PreparedStatement ps = connexion.prepareStatement(sql)) {

            ps.setInt(1, depense.getIdChantier());
            ps.setInt(2, depense.getIdCategorie());

            if (depense.getIdFournisseur() == null) {
                ps.setNull(3, Types.INTEGER);
            } else {
                ps.setInt(3, depense.getIdFournisseur());
            }

            ps.setString(4, depense.getLibelle());
            ps.setBigDecimal(5, depense.getMontant());
            ps.setDate(6, Date.valueOf(depense.getDateDepense()));
            ps.setString(7, depense.getRefFacture());
            ps.setInt(8, depense.getIdDepense());

            return ps.executeUpdate() == 1;

        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE,
                    "Erreur lors de la modification d'une dépense", e);
            return false;
        }
    }

    // 6. Supprimer une dépense
    public boolean supprimer(int id) {

        String sql = "DELETE FROM depense WHERE id_depense = ?";

        try (PreparedStatement ps = connexion.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE,
                    "Erreur lors de la suppression d'une dépense", e);
            return false;
        }
    }
}
