package com.chantier.stock.util;

import com.chantier.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.SQLException;

/** Connexion propre à chaque opération, depuis la configuration MySQL commune du groupe. */
public final class ConnexionMySQL {
    private ConnexionMySQL() {}

    public static Connection ouvrir() throws SQLException {
        return DatabaseConnection.getInstance().openNewConnection();
    }
}
