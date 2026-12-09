
package com.chantier.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AffectationDAO {

    public boolean affecterOuvrier(
            Connection connection,
            int idOuvrier,
            int idChantier
    ) throws SQLException {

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
    }
}
