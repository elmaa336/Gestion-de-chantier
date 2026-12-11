package com.chantier.service;

import com.chantier.dao.DashboardDAO;
import com.chantier.model.Chantier;
import com.chantier.model.Ouvrier;
import com.chantier.util.DatabaseException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public class DashboardService {
    private final DashboardDAO dashboardDAO;

    public DashboardService() {
        this(new DashboardDAO());
    }

    public DashboardService(DashboardDAO dashboardDAO) {
        this.dashboardDAO = Objects.requireNonNull(dashboardDAO, "dashboardDAO");
    }

    public DashboardSnapshot charger() throws DatabaseException {
        DashboardDAO.DashboardSnapshot snapshot = dashboardDAO.charger();
        List<ProjectSummary> projects = snapshot.projects().stream()
                .map(project -> new ProjectSummary(project.chantier(), project.ouvriers()))
                .toList();
        List<ExpenseCategory> expenses = snapshot.expenses().stream()
                .map(expense -> new ExpenseCategory(expense.label(), expense.amount()))
                .toList();
        return new DashboardSnapshot(
                projects,
                snapshot.activeProjects(),
                snapshot.assignedWorkers(),
                snapshot.presentWorkers(),
                snapshot.budget(),
                snapshot.spent(),
                snapshot.criticalMaterials(),
                expenses);
    }

    public long compterMateriauxCritiques() throws DatabaseException {
        return dashboardDAO.compterMateriauxCritiques();
    }

    public List<Ouvrier> listerOuvriersAffectes(int idChantier) throws DatabaseException {
        requirePositive(idChantier, "L'identifiant du chantier doit être positif.");
        return dashboardDAO.listerOuvriersAffectes(idChantier);
    }

    public void enregistrerPointage(
            int idOuvrier, int idChantier, int idUtilisateur, String statut, BigDecimal heures)
            throws DatabaseException {
        requirePositive(idOuvrier, "L'identifiant de l'ouvrier doit être positif.");
        requirePositive(idChantier, "L'identifiant du chantier doit être positif.");
        requirePositive(idUtilisateur, "L'identifiant de l'utilisateur doit être positif.");
        if (statut == null || !List.of("Present", "Absent", "Retard").contains(statut)) {
            throw new IllegalArgumentException("Le statut du pointage est invalide.");
        }
        if (heures == null || heures.signum() < 0 || heures.compareTo(BigDecimal.valueOf(24)) > 0) {
            throw new IllegalArgumentException("Le nombre d'heures doit être compris entre 0 et 24.");
        }
        dashboardDAO.enregistrerPointage(idOuvrier, idChantier, idUtilisateur, statut, heures);
        com.chantier.util.BusEvenementsDonnees.getInstance()
                .notifier(com.chantier.util.BusEvenementsDonnees.TypeEvenement.POINTAGE);
    }

    private void requirePositive(int value, String message) {
        if (value <= 0) {
            throw new IllegalArgumentException(message);
        }
    }

    public record ProjectSummary(Chantier chantier, int ouvriers) { }

    public record ExpenseCategory(String label, BigDecimal amount) { }

    public record DashboardSnapshot(
            List<ProjectSummary> projects,
            long activeProjects,
            int assignedWorkers,
            int presentWorkers,
            BigDecimal budget,
            BigDecimal spent,
            long criticalMaterials,
            List<ExpenseCategory> expenses) {
        public DashboardSnapshot {
            projects = List.copyOf(projects);
            expenses = List.copyOf(expenses);
        }
    }
}
