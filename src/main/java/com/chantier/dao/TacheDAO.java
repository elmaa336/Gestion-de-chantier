package com.chantier.dao;

import com.chantier.model.Tache;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Accès JDBC aux tâches et à leurs ouvriers responsables. */
public class TacheDAO {
    public List<Tache> listerParPhase(int idPhase) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        String sql = """
                SELECT t.*, CONCAT_WS(' ', o.prenom, o.nom) AS nom_responsable
                FROM tache t
                LEFT JOIN ouvrier o
                    ON o.id_ouvrier = t.id_ouvrier_responsable
                WHERE t.id_phase = ?
                ORDER BY t.date_fin_prevue, t.id_tache
                """;

        List<Tache> taches = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idPhase);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    taches.add(map(resultSet));
                }
            }
        }
        return taches;
        });
    }

    /**
     * Liste les tâches d'un chantier en une seule jointure, sans requête par phase.
     */
    public List<Tache> listerParChantier(int idChantier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = """
                    SELECT t.*, CONCAT_WS(' ', o.prenom, o.nom) AS nom_responsable
                    FROM tache t
                    JOIN phase p ON p.id_phase = t.id_phase
                    LEFT JOIN ouvrier o ON o.id_ouvrier = t.id_ouvrier_responsable
                    WHERE p.id_chantier = ?
                    ORDER BY p.ordre, p.id_phase, t.date_fin_prevue, t.id_tache
                    """;
            List<Tache> taches = new ArrayList<>();
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, idChantier);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        taches.add(map(resultSet));
                    }
                }
            }
            return taches;
        });
    }

    public int compterParChantier(int idChantier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        String sql = """
                SELECT COUNT(*)
                FROM tache t
                JOIN phase p ON p.id_phase = t.id_phase
                WHERE p.id_chantier = ?
                """;

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idChantier);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
        });
    }

    public void ajouter(Tache tache) throws DatabaseException {
        SqlExceptionHandler.run(() -> {
        String sql = """
                INSERT INTO tache (
                    id_phase,
                    id_ouvrier_responsable,
                    titre,
                    date_debut,
                    date_fin_prevue,
                    date_fin_reelle,
                    avancement,
                    statut
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql,
                     Statement.RETURN_GENERATED_KEYS
             )) {
            bind(statement, tache);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DatabaseException("La création de la tâche a échoué, aucun identifiant n'a été généré.");
                }
                tache.setIdTache(keys.getInt(1));
            }
        }
        });
    }

    public boolean modifier(Tache tache) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        String sql = """
                UPDATE tache
                SET id_ouvrier_responsable = ?,
                    titre = ?,
                    date_debut = ?,
                    date_fin_prevue = ?,
                    date_fin_reelle = ?,
                    avancement = ?,
                    statut = ?
                WHERE id_tache = ? AND id_phase = ?
                """;

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, tache.getIdOuvrierResponsable());
            statement.setString(2, tache.getTitre());
            setDate(statement, 3, tache.getDateDebut());
            setDate(statement, 4, tache.getDateFinPrevue());
            setDate(statement, 5, tache.getDateFinReelle());
            statement.setInt(6, tache.getAvancement());
            statement.setString(7, tache.getStatut());
            statement.setInt(8, tache.getIdTache());
            statement.setInt(9, tache.getIdPhase());
            return statement.executeUpdate() > 0;
        }
        });
    }

    public boolean supprimer(int idTache) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM tache WHERE id_tache = ?"
             )) {
            statement.setInt(1, idTache);
            return statement.executeUpdate() > 0;
        }
        });
    }

    public boolean modifierAvancement(
            Tache tache,
            Integer idUtilisateur,
            String commentaire
    ) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
        String lireAvancement =
                "SELECT avancement FROM tache WHERE id_tache = ? FOR UPDATE";
        String mettreAJour = """
                UPDATE tache
                SET id_ouvrier_responsable = ?,
                    titre = ?,
                    date_debut = ?,
                    date_fin_prevue = ?,
                    date_fin_reelle = ?,
                    avancement = ?,
                    statut = ?
                WHERE id_tache = ? AND id_phase = ?
                """;

        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            boolean autoCommitInitial = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                int ancienAvancement;
                try (PreparedStatement statement =
                             connection.prepareStatement(lireAvancement)) {
                    statement.setInt(1, tache.getIdTache());
                    try (ResultSet resultSet = statement.executeQuery()) {
                        if (!resultSet.next()) {
                            connection.rollback();
                            return false;
                        }
                        ancienAvancement = resultSet.getInt(1);
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(mettreAJour)) {
                    statement.setObject(1, tache.getIdOuvrierResponsable());
                    statement.setString(2, tache.getTitre());
                    setDate(statement, 3, tache.getDateDebut());
                    setDate(statement, 4, tache.getDateFinPrevue());
                    setDate(statement, 5, tache.getDateFinReelle());
                    statement.setInt(6, tache.getAvancement());
                    statement.setString(7, tache.getStatut());
                    statement.setInt(8, tache.getIdTache());
                    statement.setInt(9, tache.getIdPhase());

                    if (statement.executeUpdate() == 0) {
                        connection.rollback();
                        return false;
                    }
                }

                if (ancienAvancement != tache.getAvancement()) {
                    insererHistorique(
                            connection,
                            tache.getIdTache(),
                            idUtilisateur,
                            ancienAvancement,
                            tache.getAvancement(),
                            commentaire
                    );
                }

                connection.commit();
                return true;
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            } finally {
                connection.setAutoCommit(autoCommitInitial);
            }
        }
        });
    }

    private void rollback(Connection connection, Exception failure) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }

    private void insererHistorique(
            Connection connection,
            int idTache,
            Integer idUtilisateur,
            int ancienAvancement,
            int nouvelAvancement,
            String commentaire
    ) throws SQLException {
        String sql = """
                INSERT INTO historique_tache (
                    id_tache,
                    id_utilisateur,
                    avancement_avant,
                    avancement_apres,
                    commentaire
                ) VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idTache);
            if (idUtilisateur == null) {
                statement.setNull(2, Types.INTEGER);
            } else {
                statement.setInt(2, idUtilisateur);
            }
            statement.setInt(3, ancienAvancement);
            statement.setInt(4, nouvelAvancement);
            statement.setString(5, commentaire);
            statement.executeUpdate();
        }
    }

    private void bind(PreparedStatement statement, Tache tache) throws SQLException {
        statement.setInt(1, tache.getIdPhase());
        statement.setObject(2, tache.getIdOuvrierResponsable());
        statement.setString(3, tache.getTitre());
        setDate(statement, 4, tache.getDateDebut());
        setDate(statement, 5, tache.getDateFinPrevue());
        setDate(statement, 6, tache.getDateFinReelle());
        statement.setInt(7, tache.getAvancement());
        statement.setString(8, tache.getStatut());
    }

    private void setDate(
            PreparedStatement statement,
            int index,
            LocalDate date
    ) throws SQLException {
        if (date == null) {
            statement.setNull(index, Types.DATE);
        } else {
            statement.setDate(index, Date.valueOf(date));
        }
    }

    private Tache map(ResultSet resultSet) throws SQLException {
        Date dateDebut = resultSet.getDate("date_debut");
        Date dateFinPrevue = resultSet.getDate("date_fin_prevue");
        Date dateFinReelle = resultSet.getDate("date_fin_reelle");
        int idOuvrier = resultSet.getInt("id_ouvrier_responsable");
        Integer idOuvrierResponsable = resultSet.wasNull() ? null : idOuvrier;

        return new Tache(
                resultSet.getInt("id_tache"),
                resultSet.getInt("id_phase"),
                idOuvrierResponsable,
                resultSet.getString("titre"),
                dateDebut == null ? null : dateDebut.toLocalDate(),
                dateFinPrevue == null ? null : dateFinPrevue.toLocalDate(),
                dateFinReelle == null ? null : dateFinReelle.toLocalDate(),
                resultSet.getInt("avancement"),
                resultSet.getString("statut"),
                resultSet.getString("nom_responsable")
        );
    }
}