
package com.chantier.dao;

import com.chantier.util.DatabaseConnection;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class PointageDAOTest {

    private final PointageDAO dao = new PointageDAO();

    @Test
    void testerStatistiquesParStatut() throws Exception {

        try (Connection connection =
                     DatabaseConnection.getInstance().getConnection()) {

            Map<String, Integer> statistiques =
                    dao.statistiquesParStatut(connection);

            assertNotNull(statistiques);

            assertTrue(statistiques.containsKey("Present")
                    || statistiques.containsKey("Absent"));

            assertTrue(statistiques.values().stream()
                    .allMatch(nombre -> nombre != null && nombre >= 0));

            int total = statistiques.values()
                    .stream()
                    .mapToInt(Integer::intValue)
                    .sum();

            assertTrue(total >= 0);
        }
    }
}
