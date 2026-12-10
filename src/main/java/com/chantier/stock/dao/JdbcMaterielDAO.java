package com.chantier.stock.dao;

import com.chantier.stock.model.Materiel;
import com.chantier.stock.util.ConnexionMySQL;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class JdbcMaterielDAO {
    public List<Materiel> lister() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            List<Materiel> materiels = new ArrayList<>();
            try (var connection = ConnexionMySQL.ouvrir();
                 var statement = connection.prepareStatement("SELECT * FROM materiel ORDER BY nom");
                 var resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    materiels.add(new Materiel(
                            resultSet.getInt("id_materiel"),
                            resultSet.getString("nom"),
                            resultSet.getString("reference"),
                            resultSet.getString("etat"),
                            resultSet.getBoolean("disponible")));
                }
            }
            return materiels;
        });
    }

    public void ajouter(String nom, String reference, String etat) throws DatabaseException {
        SqlExceptionHandler.run(() -> {
            new Materiel(0, nom, reference, etat, true);
            try (var connection = ConnexionMySQL.ouvrir();
                 var statement = connection.prepareStatement(
                         "INSERT INTO materiel(nom,reference,etat,disponible) VALUES (?,?,?,TRUE)")) {
                statement.setString(1, nom);
                statement.setString(2, reference);
                statement.setString(3, etat);
                statement.executeUpdate();
            }
        });
    }

    public void modifier(int id, String nom, String reference, String etat) throws DatabaseException {
        SqlExceptionHandler.run(() -> {
            new Materiel(id, nom, reference, etat, true);
            try (var connection = ConnexionMySQL.ouvrir();
                 var statement = connection.prepareStatement(
                         "UPDATE materiel SET nom=?,reference=?,etat=? WHERE id_materiel=?")) {
                statement.setString(1, nom);
                statement.setString(2, reference);
                statement.setString(3, etat);
                statement.setInt(4, id);
                if (statement.executeUpdate() != 1) {
                    throw new DatabaseException("Matériel introuvable.");
                }
            }
        });
    }

    public void supprimer(int id) throws DatabaseException {
        SqlExceptionHandler.run(() -> {
            try (var connection = ConnexionMySQL.ouvrir();
                 var statement = connection.prepareStatement("DELETE FROM materiel WHERE id_materiel=?")) {
                statement.setInt(1, id);
                statement.executeUpdate();
            }
        });
    }

    public void affecter(int idMateriel, int idChantier, LocalDate debut) throws DatabaseException {
        SqlExceptionHandler.run(() -> {
            try (var connection = ConnexionMySQL.ouvrir()) {
                connection.setAutoCommit(false);
                try {
                    boolean disponible;
                    try (var statement = connection.prepareStatement(
                            "SELECT disponible FROM materiel WHERE id_materiel=? FOR UPDATE")) {
                        statement.setInt(1, idMateriel);
                        try (var resultSet = statement.executeQuery()) {
                            if (!resultSet.next()) {
                                throw new DatabaseException("Matériel introuvable.");
                            }
                            disponible = resultSet.getBoolean(1);
                        }
                    }
                    if (!disponible) {
                        throw new IllegalArgumentException("Matériel déjà affecté.");
                    }
                    try (var statement = connection.prepareStatement(
                            "INSERT INTO affectation_materiel(id_materiel,id_chantier,date_debut,date_fin) "
                                    + "VALUES (?,?,?,NULL)")) {
                        statement.setInt(1, idMateriel);
                        statement.setInt(2, idChantier);
                        statement.setDate(3, java.sql.Date.valueOf(debut));
                        statement.executeUpdate();
                    }
                    try (var statement = connection.prepareStatement(
                            "UPDATE materiel SET disponible=FALSE WHERE id_materiel=?")) {
                        statement.setInt(1, idMateriel);
                        statement.executeUpdate();
                    }
                    connection.commit();
                } catch (SQLException | DatabaseException | RuntimeException exception) {
                    rollback(connection, exception);
                    throw exception;
                }
            }
        });
    }

    public void liberer(int idMateriel, LocalDate dateFin) throws DatabaseException {
        SqlExceptionHandler.run(() -> {
            try (var connection = ConnexionMySQL.ouvrir()) {
                connection.setAutoCommit(false);
                try {
                    int changed;
                    try (var statement = connection.prepareStatement(
                            "UPDATE affectation_materiel SET date_fin=? WHERE id_materiel=? "
                                    + "AND date_fin IS NULL AND date_debut<=?")) {
                        statement.setDate(1, java.sql.Date.valueOf(dateFin));
                        statement.setInt(2, idMateriel);
                        statement.setDate(3, java.sql.Date.valueOf(dateFin));
                        changed = statement.executeUpdate();
                    }
                    if (changed != 1) {
                        throw new IllegalArgumentException(
                                "Affectation en cours introuvable ou date invalide.");
                    }
                    try (var statement = connection.prepareStatement(
                            "UPDATE materiel SET disponible=TRUE WHERE id_materiel=?")) {
                        statement.setInt(1, idMateriel);
                        statement.executeUpdate();
                    }
                    connection.commit();
                } catch (SQLException | RuntimeException exception) {
                    rollback(connection, exception);
                    throw exception;
                }
            }
        });
    }

    private void rollback(java.sql.Connection connection, Exception failure) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }
}
