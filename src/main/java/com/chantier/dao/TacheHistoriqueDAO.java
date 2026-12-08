package com.chantier.dao;

import com.chantier.model.TacheHistorique;
import com.chantier.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Accès JDBC à l'historique d'avancement des tâches.
 *
 * <p>Requête paramétrée unique, jointure avec l'utilisateur auteur de la
 * modification (la colonne est left-joinée : un utilisateur supprimé ne
 * doit pas masquer l'entrée d'historique).</p>
 */
public class TacheHistoriqueDAO {

    /** Liste les entrées d'historique d'une tâche, de la plus récente à la plus ancienne. */
    public List<TacheHistorique> listerParTache(int idTache) throws SQLException {
        String sql = """
                SELECT h.id_historique, h.id_utilisateur, h.avancement_avant,
                       h.avancement_apres, h.commentaire, h.date_modification,
                       u.nom AS nom_utilisateur
                FROM historique_tache h
                LEFT JOIN utilisateur u ON u.id_user = h.id_utilisateur
                WHERE h.id_tache = ?
                ORDER BY h.date_modification DESC
                """;

        List<TacheHistorique> resultats = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idTache);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    int idUtilisateur = resultSet.getInt("id_utilisateur");
                    Integer utilisateur = resultSet.wasNull() ? null : idUtilisateur;
                    Timestamp date = resultSet.getTimestamp("date_modification");

                    resultats.add(new TacheHistorique(
                            resultSet.getInt("id_historique"),
                            idTache,
                            utilisateur,
                            resultSet.getString("nom_utilisateur"),
                            resultSet.getInt("avancement_avant"),
                            resultSet.getInt("avancement_apres"),
                            resultSet.getString("commentaire"),
                            date == null ? null : date.toLocalDateTime()));
                }
            }
        }
        return resultats;
    }
}
