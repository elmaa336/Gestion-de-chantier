package com.chantier.dao;

import com.chantier.model.Chantier;
import com.chantier.model.Ouvrier;
import com.chantier.service.dto.AvancementParChantier;
import com.chantier.util.DatabaseConnection;
import com.chantier.util.DatabaseException;
import com.chantier.util.SqlExceptionHandler;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Read-only dashboard aggregates and attendance actions. */
public class DashboardDAO {

    private static final String SQL_LOW_STOCK =
            "SELECT COUNT(*) FROM materiau WHERE seuil_minimum > 0 AND quantite_stock <= seuil_minimum";

    /**
     * Charge tout l'instantané du tableau de bord sur une seule connexion poolée
     * (au lieu de 8 connexions distinctes).
     */
    public DashboardSnapshot charger() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                List<ProjectSummary> projects = chargerChantiers(connection);
                long activeProjects = compterChantiersActifs(connection);
                int assignedWorkers = compterOuvriersAffectes(connection);
                int presentWorkers = compterOuvriersPresents(connection);
                BigDecimal budget = lireMontant(connection,
                        "SELECT COALESCE(SUM(budget_previsionnel), 0) FROM chantier");
                BigDecimal spent = lireMontant(connection,
                        "SELECT COALESCE(SUM(montant), 0) FROM depense");
                long lowStock = lireNombre(connection, SQL_LOW_STOCK);

                return new DashboardSnapshot(
                        projects,
                        activeProjects,
                        assignedWorkers,
                        presentWorkers,
                        budget,
                        spent,
                        lowStock,
                        chargerDepensesParCategorie(connection)
                );
            }
        });
    }

    /** Compte rapidement les matériaux sous leur seuil minimum (une seule requête légère). */
    public long compterMateriauxCritiques() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
                return lireNombre(connection, SQL_LOW_STOCK);
            }
        });
    }

    /**
     * Avancement à deux niveaux de chaque chantier actif (« En cours »).
     *
     * <p>Une seule requête d'agrégation optimisée, sans appels N+1 :
     * la sous-requête calcule le taux de chaque phase (moyenne de l'avancement
     * de ses tâches, 0 si aucune tâche), puis la requête externe fait la moyenne
     * équitable de ces taux par chantier. Les chantiers actifs sans phase
     * apparaissent avec un taux de 0 %.</p>
     */
    public List<AvancementParChantier> listerAvancementParChantierActif() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = """
                    SELECT c.id_chantier, c.nom,
                           COALESCE(ROUND(AVG(ph.avancement_phase)), 0) AS avancement
                    FROM chantier c
                    LEFT JOIN (
                        SELECT p.id_chantier, p.id_phase,
                               COALESCE(AVG(t.avancement), 0) AS avancement_phase
                        FROM phase p
                        LEFT JOIN tache t ON t.id_phase = p.id_phase
                        GROUP BY p.id_chantier, p.id_phase
                    ) ph ON ph.id_chantier = c.id_chantier
                    WHERE LOWER(TRIM(c.etat)) = 'en cours'
                    GROUP BY c.id_chantier, c.nom
                    ORDER BY c.nom
                    """;

            List<AvancementParChantier> resultats = new ArrayList<>();
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    resultats.add(new AvancementParChantier(
                            rs.getInt("id_chantier"),
                            rs.getString("nom"),
                            rs.getInt("avancement")));
                }
            }
            return resultats;
        });
    }

    /**
     * Compte les tâches par statut effectif, pour le camembert du tableau de bord.
     *
     * <p>Le statut « En retard » n'est pas stocké en base : il est dérivé ici
     * même (échéance passée et avancement inférieur à 100 %), conformément à
     * {@code Tache.estEnRetard()}. Un seul appel SQL, sans jointure inutile.</p>
     *
     * @return un map « statut brut → nombre de tâches » (la normalisation des
     *         libellés est déléguée au service de statistiques)
     */
    public Map<String, Long> compterTachesParStatut() throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = """
                    SELECT CASE
                               WHEN t.avancement >= 100 THEN 'Terminée'
                               WHEN t.date_fin_prevue IS NOT NULL
                                    AND t.date_fin_prevue < CURRENT_DATE THEN 'En retard'
                               ELSE COALESCE(NULLIF(TRIM(t.statut), ''), 'A faire')
                           END AS statut_effectif,
                           COUNT(*) AS nb_taches
                    FROM tache t
                    GROUP BY statut_effectif
                    """;

            Map<String, Long> comptes = new HashMap<>();
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    comptes.put(rs.getString("statut_effectif"), rs.getLong("nb_taches"));
                }
            }
            return comptes;
        });
    }

    public List<Ouvrier> listerOuvriersAffectes(int idChantier) throws DatabaseException {
        return SqlExceptionHandler.call(() -> {
            String sql = """
                    SELECT DISTINCT o.id_ouvrier, o.nom, o.prenom, o.cin, o.telephone,
                           o.salaire_jour, o.id_qualification, o.actif
                    FROM affectation a
                    JOIN ouvrier o ON o.id_ouvrier = a.id_ouvrier
                    WHERE a.id_chantier = ?
                      AND a.date_debut <= CURRENT_DATE
                      AND (a.date_fin IS NULL OR a.date_fin >= CURRENT_DATE)
                      AND o.actif = 1
                    ORDER BY o.nom, o.prenom
                    """;
            List<Ouvrier> workers = new ArrayList<>();
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, idChantier);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        workers.add(new Ouvrier(
                                rs.getInt("id_ouvrier"), rs.getString("nom"), rs.getString("prenom"),
                                rs.getString("cin"), rs.getString("telephone"), rs.getDouble("salaire_jour"),
                                rs.getInt("id_qualification"), rs.getBoolean("actif")
                        ));
                    }
                }
            }
            return workers;
        });
    }

    public void enregistrerPointage(int idOuvrier, int idChantier, int idUtilisateur,
                                    String statut, BigDecimal heures) throws DatabaseException {
        SqlExceptionHandler.run(() -> {
            String updateSql = """
                    UPDATE pointage
                    SET statut = ?, heures = ?, id_user = ?
                    WHERE id_ouvrier = ? AND id_chantier = ? AND date_pointage = CURRENT_DATE
                    """;
            try (Connection connection = DatabaseConnection.getInstance().getConnection();
                 PreparedStatement update = connection.prepareStatement(updateSql)) {
                update.setString(1, statut);
                update.setBigDecimal(2, heures);
                update.setInt(3, idUtilisateur);
                update.setInt(4, idOuvrier);
                update.setInt(5, idChantier);
                if (update.executeUpdate() > 0) {
                    return;
                }

                String insertSql = """
                        INSERT INTO pointage (id_ouvrier, id_chantier, id_user, date_pointage, statut, heures)
                        VALUES (?, ?, ?, CURRENT_DATE, ?, ?)
                        """;
                try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    insert.setInt(1, idOuvrier);
                    insert.setInt(2, idChantier);
                    insert.setInt(3, idUtilisateur);
                    insert.setString(4, statut);
                    insert.setBigDecimal(5, heures);
                    insert.executeUpdate();
                }
            }
        });
    }

    private List<ProjectSummary> chargerChantiers(Connection connection) throws SQLException {
        String sql = """
                SELECT c.id_chantier, c.nom, c.client, c.adresse, c.budget_previsionnel,
                       c.etat, c.date_debut, c.date_fin_prevue, c.id_chef, c.id_conducteur,
                       COALESCE(p.avancement, 0) AS avancement,
                       COUNT(DISTINCT CASE
                           WHEN a.date_debut <= CURRENT_DATE
                             AND (a.date_fin IS NULL OR a.date_fin >= CURRENT_DATE)
                           THEN a.id_ouvrier END) AS ouvriers
                FROM chantier c
                LEFT JOIN (
                    SELECT phases_progression.id_chantier,
                           ROUND(AVG(phases_progression.avancement_phase)) AS avancement
                    FROM (
                        SELECT p.id_chantier, p.id_phase,
                               COALESCE(AVG(t.avancement), 0) AS avancement_phase
                        FROM phase p
                        LEFT JOIN tache t ON t.id_phase = p.id_phase
                        GROUP BY p.id_chantier, p.id_phase
                    ) phases_progression
                    GROUP BY phases_progression.id_chantier
                ) p ON p.id_chantier = c.id_chantier
                LEFT JOIN affectation a ON a.id_chantier = c.id_chantier
                GROUP BY c.id_chantier, c.nom, c.client, c.adresse, c.budget_previsionnel,
                         c.etat, c.date_debut, c.date_fin_prevue, c.id_chef, c.id_conducteur,
                         p.avancement
                ORDER BY CASE WHEN LOWER(c.etat) = 'en cours' THEN 0 ELSE 1 END,
                         c.id_chantier DESC
                """;
        List<ProjectSummary> projects = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                Date start = rs.getDate("date_debut");
                Date finish = rs.getDate("date_fin_prevue");
                int chef = rs.getInt("id_chef");
                Integer idChef = rs.wasNull() ? null : chef;
                int conducteur = rs.getInt("id_conducteur");
                Integer idConducteur = rs.wasNull() ? null : conducteur;
                BigDecimal budget = rs.getBigDecimal("budget_previsionnel");
                Chantier chantier = new Chantier(
                        rs.getInt("id_chantier"), rs.getString("nom"), rs.getString("client"),
                        rs.getString("adresse"), budget == null ? BigDecimal.ZERO : budget,
                        rs.getString("etat"), start == null ? null : start.toLocalDate(),
                        finish == null ? null : finish.toLocalDate(), idChef, idConducteur
                );
                chantier.setAvancement(rs.getInt("avancement"));
                projects.add(new ProjectSummary(chantier, rs.getInt("ouvriers")));
            }
        }
        return projects;
    }

    private long compterChantiersActifs(Connection connection) throws SQLException {
        return lireNombre(connection, "SELECT COUNT(*) FROM chantier WHERE LOWER(TRIM(etat)) = 'en cours'");
    }

    private int compterOuvriersAffectes(Connection connection) throws SQLException {
        return (int) lireNombre(connection, """
                SELECT COUNT(DISTINCT a.id_ouvrier)
                FROM affectation a
                JOIN chantier c ON c.id_chantier = a.id_chantier
                JOIN ouvrier o ON o.id_ouvrier = a.id_ouvrier
                WHERE LOWER(TRIM(c.etat)) = 'en cours'
                  AND a.date_debut <= CURRENT_DATE
                  AND (a.date_fin IS NULL OR a.date_fin >= CURRENT_DATE)
                  AND o.actif = 1
                """);
    }

    private int compterOuvriersPresents(Connection connection) throws SQLException {
        return (int) lireNombre(connection, """
                SELECT COUNT(DISTINCT p.id_ouvrier)
                FROM pointage p
                JOIN chantier c ON c.id_chantier = p.id_chantier
                WHERE p.date_pointage = CURRENT_DATE
                  AND LOWER(TRIM(p.statut)) IN ('present', 'présent')
                  AND LOWER(TRIM(c.etat)) = 'en cours'
                """);
    }

    private BigDecimal lireMontant(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            if (!rs.next()) {
                return BigDecimal.ZERO;
            }
            BigDecimal amount = rs.getBigDecimal(1);
            return amount == null ? BigDecimal.ZERO : amount;
        }
    }

    private long lireNombre(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0;
        }
    }

    private List<ExpenseCategory> chargerDepensesParCategorie(Connection connection) throws SQLException {
        String sql = """
                SELECT c.libelle, COALESCE(SUM(d.montant), 0) AS total
                FROM categorie_depense c
                LEFT JOIN depense d ON d.id_categorie = c.id_categorie
                GROUP BY c.id_categorie, c.libelle
                HAVING SUM(d.montant) > 0
                ORDER BY total DESC
                """;
        List<ExpenseCategory> categories = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                BigDecimal total = rs.getBigDecimal("total");
                categories.add(new ExpenseCategory(
                        rs.getString("libelle"),
                        total == null ? BigDecimal.ZERO : total));
            }
        }
        return categories;
    }

    public record ProjectSummary(Chantier chantier, int ouvriers) { }
    public record ExpenseCategory(String label, BigDecimal amount) { }
    public record DashboardSnapshot(List<ProjectSummary> projects, long activeProjects,
                                    int assignedWorkers, int presentWorkers, BigDecimal budget,
                                    BigDecimal spent, long criticalMaterials,
                                    List<ExpenseCategory> expenses) {
        public DashboardSnapshot {
            projects = List.copyOf(projects);
            expenses = List.copyOf(expenses);
        }
    }
}
