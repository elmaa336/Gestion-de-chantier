package com.chantier;

import com.chantier.util.DatabaseConnection;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class DatabaseConnectionTest {
    @Test
    void connectsToDatabase() throws SQLException {
        Connection connection = DatabaseConnection.getInstance().getConnection();

        assertNotNull(connection);
        assertFalse(connection.isClosed());
    }
}
