package util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/gestion_de_chantier";
    private static final String USER = "root";
    private static final String PASSWORD = "votre_mot_de_passe";

    private Connection connection;

    private DatabaseConnection() {
    }

    private static class InstanceHolder {
        private static final DatabaseConnection INSTANCE = new DatabaseConnection();
    }

    public static DatabaseConnection getInstance() {
        return InstanceHolder.INSTANCE;
    }

    public synchronized Connection getConnection() throws SQLException, ClassNotFoundException {
        if (connection == null || connection.isClosed()) {
            loadDriver();
            connection = DriverManager.getConnection(URL, USER, PASSWORD);
        }
        return connection;
    }

    public synchronized void closeConnection() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
            connection = null;
        }
    }

    private void loadDriver() throws ClassNotFoundException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException mysqlDriverMissing) {
            try {
                Class.forName("org.mariadb.jdbc.Driver");
            } catch (ClassNotFoundException mariadbDriverMissing) {
                mariadbDriverMissing.addSuppressed(mysqlDriverMissing);
                throw mariadbDriverMissing;
            }
        }
    }
}