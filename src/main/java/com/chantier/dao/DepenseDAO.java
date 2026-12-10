package com.chantier.dao;

import com.chantier.model.Depense;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class DepenseDAO {

    public boolean ajouter(Depense depense, int idUser) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = """
                INSERT INTO depense
                (id_chantier, id_categorie, id_fournisseur,
                 id_user, libelle, montant, date_depense)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, depense.getIdChantier());
                statement.setInt(2, depense.getIdCategorie());
                if (depense.getIdFournisseur() == null) {
                    statement.setNull(3, Types.INTEGER);
                } else {
                    statement.setInt(3, depense.getIdFournisseur());
                }
                statement.setInt(4, idUser);
                statement.setString(5, depense.getLibelle());
                statement.setBigDecimal(6, depense.getMontant());
                statement.setDate(7, Date.valueOf(depense.getDateDepense()));
                return statement.executeUpdate() > 0;
            }
        });
    }

    public List<Depense> afficherToutes() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = """
                SELECT id_depense, id_chantier, id_categorie,
                       id_fournisseur, id_user, libelle,
                       montant, date_depense, ref_facture
                FROM depense
                ORDER BY date_depense DESC
                """;
            List<Depense> depenses = new ArrayList<>();
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    depenses.add(convertirDepense(resultSet));
                }
            }
            return depenses;
        });
    }

    public List<Depense> afficherParChantier(int idChantier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = """
                SELECT id_depense, id_chantier, id_categorie,
                       id_fournisseur, id_user, libelle,
                       montant, date_depense, ref_facture
                FROM depense
                WHERE id_chantier = ?
                ORDER BY date_depense DESC
                """;
            List<Depense> depenses = new ArrayList<>();
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, idChantier);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        depenses.add(convertirDepense(resultSet));
                    }
                }
            }
            return depenses;
        });
    }

    private Depense convertirDepense(ResultSet resultSet) throws SQLException {
        Depense depense = new Depense();
        depense.setIdDepense(resultSet.getInt("id_depense"));
        depense.setIdChantier(resultSet.getInt("id_chantier"));
        depense.setIdCategorie(resultSet.getInt("id_categorie"));

        int fournisseur = resultSet.getInt("id_fournisseur");
        depense.setIdFournisseur(resultSet.wasNull() ? null : fournisseur);
        depense.setIdUser(resultSet.getInt("id_user"));
        depense.setLibelle(resultSet.getString("libelle"));
        depense.setMontant(resultSet.getBigDecimal("montant"));

        Date date = resultSet.getDate("date_depense");
        if (date != null) {
            depense.setDateDepense(date.toLocalDate());
        }
        depense.setRefFacture(resultSet.getString("ref_facture"));
        return depense;
    }

    public boolean modifier(Depense depense) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = """
                UPDATE depense
                SET id_chantier = ?,
                    id_categorie = ?,
                    libelle = ?,
                    montant = ?,
                    date_depense = ?
                WHERE id_depense = ?
                """;
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, depense.getIdChantier());
                statement.setInt(2, depense.getIdCategorie());
                statement.setString(3, depense.getLibelle());
                statement.setBigDecimal(4, depense.getMontant());
                statement.setDate(5, Date.valueOf(depense.getDateDepense()));
                statement.setInt(6, depense.getIdDepense());
                return statement.executeUpdate() > 0;
            }
        });
    }

    public boolean supprimer(int id) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "DELETE FROM depense WHERE id_depense = ?")) {
                statement.setInt(1, id);
                return statement.executeUpdate() > 0;
            }
        });
    }
}
