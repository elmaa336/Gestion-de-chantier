-- A importer une seule fois dans une base existante.
-- L'ancienne colonne id_responsable reste intacte pour conserver ses references
-- aux comptes utilisateur. Les nouvelles affectations utilisent la nouvelle colonne.
ALTER TABLE tache
  ADD COLUMN id_ouvrier_responsable INT DEFAULT NULL AFTER id_phase,
  ADD KEY idx_tache_ouvrier_responsable (id_ouvrier_responsable),
  ADD CONSTRAINT fk_tache_ouvrier_responsable
    FOREIGN KEY (id_ouvrier_responsable)
    REFERENCES ouvrier (id_ouvrier) ON DELETE SET NULL;