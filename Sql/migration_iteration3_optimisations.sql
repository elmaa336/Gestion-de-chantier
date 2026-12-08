-- ============================================================================
-- Migration — Itération 3 (évolution 4) : optimisation des requêtes d'agrégation
-- Base : Gestion_de_chantier (MySQL / XAMPP)
-- À exécuter une fois : mysql -u root < Sql/migration_iteration3_optimisations.sql
-- ============================================================================
USE Gestion_de_chantier;

-- Index couvrant le filtre « chantiers actifs » du tableau de bord
-- (WHERE LOWER(TRIM(etat)) = 'en cours') et le GROUP BY par chantier.
CREATE INDEX idx_chantier_etat ON chantier (etat);

-- Index couvrant la dérivation du statut « En retard » du camembert
-- (avancement < 100 et échéance dépassée) et le GROUP BY par phase.
CREATE INDEX idx_tache_statut_datefin ON tache (statut, date_fin_prevue, avancement);

-- Index de regroupement des phases par chantier (déjà présent dans le schéma
-- sous le nom idx_phase_chantier ; recréation idempotente non nécessaire).
-- CREATE INDEX idx_phase_chantier ON phase (id_chantier);

-- Vue optionnelle facilitant toute requête d'avancement par chantier :
-- elle matérialise le calcul à deux niveaux (moyenne des tâches par phase,
-- puis moyenne équitable des phases par chantier).
CREATE OR REPLACE VIEW v_avancement_chantier AS
SELECT ph.id_chantier,
       ROUND(AVG(ph.avancement_phase)) AS avancement
FROM (
    SELECT p.id_chantier, p.id_phase,
           COALESCE(AVG(t.avancement), 0) AS avancement_phase
    FROM phase p
    LEFT JOIN tache t ON t.id_phase = p.id_phase
    GROUP BY p.id_chantier, p.id_phase
) ph
GROUP BY ph.id_chantier;