
package com.chantier.dao;

import com.chantier.model.Depense;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DepenseDAO {

    private final Connection connexion;

    public DepenseDAO(Connection connexion) {
        this.connexion = connexion;
    }

    // 1. Ajouter une dÃ©pense
    public boolean ajouter(Depense depense, int idUser) {

        String sql = """
            INSERT INTO depense
            (id_chantier, id_categorie, id_fournisseur,
             id_user, libelle, montant, date_depense)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps =
                connexion.prepareStatement(sql)) {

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

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Erreur ajout : " + e.getMessage());
            return false;
        }
    }

    // 2. Afficher toutes les dÃ©penses
    public List<Depense> afficherToutes() {

        List<Depense> liste = new ArrayList<>();

        String sql = """
            SELECT id_depense, id_chantier, id_categorie,
                   id_fournisseur, id_user, libelle,
                   montant, date_depense, ref_facture
            FROM depense
            ORDER BY date_depense DESC
            """;

        try (PreparedStatement ps =
                connexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                liste.add(convertirDepense(rs));
            }

        } catch (SQLException e) {
            System.out.println("Erreur affichage : " + e.getMessage());
        }

        return liste;
    }

    // 3. Afficher par chantier
    public List<Depense> afficherParChantier(int idChantier) {

        List<Depense> liste = new ArrayList<>();

        String sql = """
            SELECT id_depense, id_chantier, id_categorie,
                   id_fournisseur, id_user, libelle,
                   montant, date_depense, ref_facture
            FROM depense
            WHERE id_chantier = ?
            ORDER BY date_depense DESC
            """;

        try (PreparedStatement ps =
                connexion.prepareStatement(sql)) {

            ps.setInt(1, idChantier);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(convertirDepense(rs));
                }
            }

        } catch (SQLException e) {
            System.out.println("Erreur chantier : " + e.getMessage());
        }

        return liste;
    }

    // Convertir une ligne SQL en objet Depense
    private Depense convertirDepense(ResultSet rs)
            throws SQLException {

        Depense d = new Depense();

        d.setIdDepense(rs.getInt("id_depense"));
        d.setIdChantier(rs.getInt("id_chantier"));
        d.setIdCategorie(rs.getInt("id_categorie"));

        int fournisseur = rs.getInt("id_fournisseur");
        d.setIdFournisseur(
            rs.wasNull() ? null : fournisseur
        );

        d.setIdUser(rs.getInt("id_user"));
        d.setLibelle(rs.getString("libelle"));
        d.setMontant(rs.getBigDecimal("montant"));

        Date date = rs.getDate("date_depense");
        if (date != null) {
            d.setDateDepense(date.toLocalDate());
        }

        d.setRefFacture(rs.getString("ref_facture"));

        return d;
    }

    // 4. Modifier une dÃ©pense
    public boolean modifier(Depense depense) {

        String sql = """
            UPDATE depense
            SET id_chantier = ?,
                id_categorie = ?,
                libelle = ?,
                montant = ?,
                date_depense = ?
            WHERE id_depense = ?
            """;

        try (PreparedStatement ps =
                connexion.prepareStatement(sql)) {

            ps.setInt(1, depense.getIdChantier());
            ps.setInt(2, depense.getIdCategorie());
            ps.setString(3, depense.getLibelle());
            ps.setBigDecimal(4, depense.getMontant());
            ps.setDate(5, Date.valueOf(depense.getDateDepense()));
            ps.setInt(6, depense.getIdDepense());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Erreur modification : " + e.getMessage());
            return false;
        }
    }

    // 5. Supprimer une dÃ©pense
    public boolean supprimer(int id) {

        String sql =
            "DELETE FROM depense WHERE id_depense = ?";

        try (PreparedStatement ps =
                connexion.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Erreur suppression : " + e.getMessage());
            return false;
        }
    }
}
