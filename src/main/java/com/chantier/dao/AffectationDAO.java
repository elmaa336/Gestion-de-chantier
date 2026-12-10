
package com.chantier.dao;

import com.chantier.util.DatabaseConnection;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class AffectationDAO {

    public boolean affecterOuvrier(int idOuvrier, int idChantier)
            throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return affecterOuvrier(connection, idOuvrier, idChantier);
            }
        });
    }

    public boolean affecterOuvrier(
            Connection connection,
            int idOuvrier,
            int idChantier
    ) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {

        // Vérifier si l'ouvrier possède déjà une affectation active
        String verificationSQL = """
            SELECT COUNT(*)
            FROM affectation
            WHERE id_ouvrier = ?
              AND date_fin IS NULL
            """;

        try (PreparedStatement ps =
                     connection.prepareStatement(verificationSQL)) {

            ps.setInt(1, idOuvrier);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return false;
                }
            }
        }

        // Créer la nouvelle affectation
        String insertionSQL = """
            INSERT INTO affectation
                (id_ouvrier, id_chantier, date_debut, date_fin)
            VALUES (?, ?, CURRENT_DATE(), NULL)
            """;

        try (PreparedStatement ps =
                     connection.prepareStatement(insertionSQL)) {

            ps.setInt(1, idOuvrier);
            ps.setInt(2, idChantier);

            return ps.executeUpdate() > 0;
        }
        });
    }
}
