-- Migration Iteration 3 : accélération des recherches temporelles du module Dépenses.
-- À exécuter une seule fois sur la base gestion_de_chantier.
CREATE INDEX idx_depense_date ON depense (date_depense);
CREATE INDEX idx_depense_chantier_date ON depense (id_chantier, date_depense);
