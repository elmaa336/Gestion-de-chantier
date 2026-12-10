package com.chantier.dao;

import com.chantier.model.Qualification;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class QualificationDAO {

    public List<Qualification> afficherToutes(Connection connection)
            throws SQLException {

        List<Qualification> qualifications = new ArrayList<>();

        String sql = """
                SELECT id_qualification, libelle
                FROM qualification
                ORDER BY id_qualification
                """;

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                qualifications.add(
                        new Qualification(
                                rs.getInt("id_qualification"),
                                rs.getString("libelle")
                        )
                );
            }
        }

        return qualifications;
    }
}