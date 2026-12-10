
package com.chantier.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Gère la configuration et l'ouverture des connexions MySQL.
 */
public final class DatabaseConnection {

    private static DatabaseConnection instance;

    private final String url;
    private final String user;
    private final String password;

    private DatabaseConnection() {

        Properties properties = new Properties();

        try (InputStream input =
                     DatabaseConnection.class.getResourceAsStream("/db.properties")) {

            if (input == null) {
                throw new IllegalStateException(
                        "db.properties introuvable. " +
                        "Copiez db.properties.example vers db.properties."
                );
            }

            properties.load(input);

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Erreur lors du chargement de db.properties.",
                    e
            );
        }

        url = properties.getProperty("db.url");
        user = properties.getProperty("db.user");
        password = properties.getProperty("db.password");

        if (url == null || url.isBlank()
                || user == null
                || password == null) {

            throw new IllegalStateException(
                    "Configuration MySQL incomplète dans db.properties."
            );
        }
    }

    /**
     * Retourne l'instance unique du gestionnaire.
     */
    public static synchronized DatabaseConnection getInstance() {

        if (instance == null) {
            instance = new DatabaseConnection();
        }

        return instance;
    }

    /**
     * Ouvre et retourne une nouvelle connexion MySQL.
     */
    public Connection getConnection() throws SQLException {

        return DriverManager.getConnection(url, user, password);
    }
    
    /** Opens a new connection for Stock, Materiel and Depenses. */
    public Connection openNewConnection() throws SQLException { 
       return DriverManager.getConnection(url, user, password);
    }


}
