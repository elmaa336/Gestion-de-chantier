package com.chantier.dao;

import com.chantier.model.Utilisateur;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Provides CRUD and authentication operations for utilisateurs. */
public class UtilisateurDAO {
    private static final String SELECT_COLUMNS =
            "id_user, nom, login, mot_de_passe_hash, id_role, actif";

    /** Authenticates an active user using the stored credentials. */
    public Utilisateur authentifier(String login, String password) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = "SELECT " + SELECT_COLUMNS
                    + " FROM utilisateur WHERE login = ? AND mot_de_passe_hash = ? AND actif = 1";
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, login);
                statement.setString(2, password);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? mapUtilisateur(resultSet) : null;
                }
            }
        });
    }

    /** Inserts an utilisateur and assigns its generated database identifier. */
    public void ajouter(Utilisateur utilisateur) throws DatabaseException {
        SqlExceptionHandler.run(() -> {
            String sql = "INSERT INTO utilisateur (nom, login, mot_de_passe_hash, id_role, actif)"
                    + " VALUES (?, ?, ?, ?, ?)";
            try (Connection connection = connection();
                 PreparedStatement statement =
                         connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, utilisateur.getNom());
                statement.setString(2, utilisateur.getLogin());
                statement.setString(3, utilisateur.getMotDePasseHash());
                statement.setInt(4, utilisateur.getIdRole());
                statement.setBoolean(5, utilisateur.isActif());
                statement.executeUpdate();
                try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                    if (!generatedKeys.next()) {
                        throw new DatabaseException(
                                "La création de l'utilisateur a échoué, aucun identifiant n'a été généré.");
                    }
                    utilisateur.setIdUser(generatedKeys.getInt(1));
                }
            }
        });
    }

    /** Finds an utilisateur by its primary key. */
    public Utilisateur trouverParId(int id) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = "SELECT " + SELECT_COLUMNS + " FROM utilisateur WHERE id_user = ?";
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, id);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? mapUtilisateur(resultSet) : null;
                }
            }
        });
    }

    /** Returns all utilisateurs ordered by primary key. */
    public List<Utilisateur> listerTous() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = "SELECT " + SELECT_COLUMNS + " FROM utilisateur ORDER BY id_user";
            List<Utilisateur> utilisateurs = new ArrayList<>();
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    utilisateurs.add(mapUtilisateur(resultSet));
                }
            }
            return utilisateurs;
        });
    }

    /** Updates an utilisateur and reports whether a row was changed. */
    public boolean modifier(Utilisateur utilisateur) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = "UPDATE utilisateur SET nom = ?, login = ?, mot_de_passe_hash = ?,"
                    + " id_role = ?, actif = ? WHERE id_user = ?";
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, utilisateur.getNom());
                statement.setString(2, utilisateur.getLogin());
                statement.setString(3, utilisateur.getMotDePasseHash());
                statement.setInt(4, utilisateur.getIdRole());
                statement.setBoolean(5, utilisateur.isActif());
                statement.setInt(6, utilisateur.getIdUser());
                return statement.executeUpdate() > 0;
            }
        });
    }

    /** Deletes an utilisateur by primary key and reports whether a row was removed. */
    public boolean supprimer(int id) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = "DELETE FROM utilisateur WHERE id_user = ?";
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, id);
                return statement.executeUpdate() > 0;
            }
        });
    }

    public Map<Integer, String> listerRoles() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            Map<Integer, String> roles = new LinkedHashMap<>();
            String sql = "SELECT id_role, libelle FROM role ORDER BY libelle";
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    roles.put(resultSet.getInt("id_role"), resultSet.getString("libelle"));
                }
            }
            return roles;
        });
    }

    public String nomRole(int idRole) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = "SELECT libelle FROM role WHERE id_role = ?";
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, idRole);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? resultSet.getString("libelle") : null;
                }
            }
        });
    }

    private Connection connection() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    private Utilisateur mapUtilisateur(ResultSet resultSet) throws SQLException {
        return new Utilisateur(
                resultSet.getInt("id_user"),
                resultSet.getString("nom"),
                resultSet.getString("login"),
                resultSet.getString("mot_de_passe_hash"),
                resultSet.getInt("id_role"),
                resultSet.getBoolean("actif"));
    }
}
