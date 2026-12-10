package com.chantier.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Provides the application's shared database connection. */
public final class DatabaseConnection {
    private static DatabaseConnection instance;

    private final String url;
    private final String user;
    private final String password;
    private Connection connection;

    private DatabaseConnection() {
        Properties properties = new Properties();
        try (InputStream input = DatabaseConnection.class.getResourceAsStream("/db.properties")) {
            if (input == null) {
                throw new IllegalStateException(
                        "db.properties not found. Copy db.properties.example to db.properties.");
            }
            properties.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load db.properties.", e);
        }

        url = properties.getProperty("db.url", "");
        user = properties.getProperty("db.user", "");
        password = properties.getProperty("db.password", "");
    }

    /** Returns the singleton database connection manager. */
    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    /** Returns a live database connection, opening one when needed. */
    public synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed() || !connection.isValid(2)) {
            connection = DriverManager.getConnection(url, user, password);
        }
        return connection;
    }

    /** Ouvre une connexion independante pour les modules qui gerent leur propre cycle de vie. */
    public Connection openNewConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Closes the current database connection, if one is open. */
    public synchronized void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                throw new IllegalStateException("Failed to close database connection.", e);
            } finally {
                connection = null;
            }
        }
    }
}
